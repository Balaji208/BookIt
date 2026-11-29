
package com.bookit.backend.benchmark;

import com.bookit.backend.model.Genre;
import com.bookit.backend.model.Language;
import com.bookit.backend.model.Movie;
import com.bookit.backend.model.Theatre;
import com.bookit.backend.repository.MovieRepository;
import com.bookit.backend.repository.TheatreRepository;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.*;

@Component
@Profile("benchmark")
@RequiredArgsConstructor
@Slf4j
public class BenchmarkDataSeeder implements CommandLineRunner {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_TMDB_PAGES = 500;

    private static final String IMAGE_BASE_URL =
            "https://image.tmdb.org/t/p/w500";

    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;

    @Value("${bookit.tmdb.access-token}")
    private String tmdbToken;

    @Value("${bookit.tmdb.base-url}")
    private String tmdbBaseUrl;

    @Value("${bookit.benchmark.movies.target:5000}")
    private int targetMovies;

    @Value("${bookit.benchmark.theatres.target:500}")
    private int targetTheatres;

    private RestClient tmdbClient;

    @Override
    public void run(String... args) {

        if (tmdbToken == null || tmdbToken.isBlank()) {
            throw new IllegalStateException(
                    "TMDB access token is missing."
            );
        }

        tmdbClient = RestClient.builder()
                .baseUrl(tmdbBaseUrl)
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + tmdbToken
                )
                .defaultHeader(
                        HttpHeaders.ACCEPT,
                        "application/json"
                )
                .build();

        log.info("Starting benchmark data seeding...");

        seedMovies();
        seedTheatres();

        log.info("Benchmark data seeding completed.");
    }

    // --------------------------------------------------
    // MOVIE SEEDING
    // --------------------------------------------------

    private void seedMovies() {

        Set<String> existingKeys = new HashSet<>();

        for (Movie movie : movieRepository.findAll()) {
            existingKeys.add(movieKey(
                    movie.getTitle(),
                    movie.getReleaseDate()
            ));
        }

        log.info("Existing movies: {}", existingKeys.size());

        if (existingKeys.size() >= targetMovies) {
            log.info("Movie target already reached.");
            return;
        }

        int inserted = 0;

        for (int page = 1;
             page <= MAX_TMDB_PAGES
                     && existingKeys.size() < targetMovies;
             page++) {

            TmdbPage response = fetchMoviePage(page);

            if (response == null || response.results() == null
                    || response.results().isEmpty()) {
                break;
            }

            List<Movie> batch = new ArrayList<>();

            for (TmdbMovie tmdbMovie : response.results()) {

                if (existingKeys.size() >= targetMovies) {
                    break;
                }

                if (!isValidMovie(tmdbMovie)) {
                    continue;
                }

                LocalDate releaseDate =
                        LocalDate.parse(tmdbMovie.releaseDate());

                String key = movieKey(
                        tmdbMovie.title(),
                        releaseDate
                );

                if (!existingKeys.add(key)) {
                    continue;
                }

                Movie movie = mapToMovie(tmdbMovie, releaseDate);

                batch.add(movie);
            }

            if (!batch.isEmpty()) {

                movieRepository.saveAll(batch);

                inserted += batch.size();

                log.info(
                        "TMDB page {} processed. Inserted {} movies. Total: {}",
                        page,
                        batch.size(),
                        existingKeys.size()
                );
            }

            if (response.totalPages() > 0
                    && page >= response.totalPages()) {
                break;
            }

            // Avoid sending requests too aggressively.
            sleep(250);
        }

        log.info(
                "Movie seeding finished. Inserted {} new movies. Total: {}",
                inserted,
                existingKeys.size()
        );

        if (existingKeys.size() < targetMovies) {
            log.warn(
                    "Movie target not reached. Target: {}, available: {}",
                    targetMovies,
                    existingKeys.size()
            );
        }
    }

    private TmdbPage fetchMoviePage(int page) {

        log.info("Fetching TMDB movie page: {}", page);

        return tmdbClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/discover/movie")
                        .queryParam("include_adult", false)
                        .queryParam("include_video", false)
                        .queryParam("sort_by", "popularity.desc")
                        .queryParam(
                                "with_original_language",
                                "en|ta|hi|te|ml"
                        )
                        .queryParam("page", page)
                        .build())
                .retrieve()
                .body(TmdbPage.class);
    }

    private boolean isValidMovie(TmdbMovie movie) {

        if (movie.title() == null || movie.title().isBlank()) {
            return false;
        }

        if (movie.releaseDate() == null
                || movie.releaseDate().isBlank()) {
            return false;
        }

        try {
            LocalDate.parse(movie.releaseDate());
            return true;
        } catch (Exception exception) {
            return false;
        }
    }

    private Movie mapToMovie(
            TmdbMovie source,
            LocalDate releaseDate
    ) {

        Movie movie = new Movie();

        movie.setTitle(source.title());

        movie.setDescription(
                source.overview() == null
                        ? ""
                        : source.overview()
        );

        // Discover does not provide runtime.
        // Placeholder until we optionally enrich from details API.
        movie.setDurationMinutes(
                90 + Math.floorMod(source.id(), 91)
        );

        movie.setLanguage(
                mapLanguage(source.originalLanguage())
        );

        movie.setGenre(
                mapGenre(source.genreIds())
        );

        movie.setReleaseDate(releaseDate);

        // Discover does not provide certification.
        movie.setCertificate("NR");

        movie.setPosterUrl(
                source.posterPath() == null
                        ? null
                        : IMAGE_BASE_URL + source.posterPath()
        );

        movie.setActive(true);

        return movie;
    }

    private Language mapLanguage(String languageCode) {

        if (languageCode == null) {
            return Language.ENGLISH;
        }

        return switch (languageCode.toLowerCase()) {
            case "ta" -> Language.TAMIL;
            case "hi" -> Language.HINDI;
            case "te" -> Language.TELUGU;
            case "ml" -> Language.MALAYALAM;
            default -> Language.ENGLISH;
        };
    }

    private Genre mapGenre(List<Integer> genreIds) {

        if (genreIds == null) {
            return Genre.DRAMA;
        }

        // TMDB genre IDs.
        for (Integer id : genreIds) {

            switch (id) {
                case 28:
                    return Genre.ACTION;

                case 18:
                    return Genre.DRAMA;

                case 35:
                    return Genre.COMEDY;

                case 27:
                    return Genre.HORROR;

                case 878:
                    return Genre.SCI_FI;

                case 10749:
                    return Genre.ROMANCE;

                default:
                    break;
            }
        }

        return Genre.DRAMA;
    }

    private String movieKey(String title, LocalDate releaseDate) {
        return title.trim().toLowerCase()
                + "|" + releaseDate;
    }

    // --------------------------------------------------
    // THEATRE SEEDING
    // --------------------------------------------------

    private void seedTheatres() {

        List<Theatre> existing = theatreRepository.findAll();

        Set<String> existingKeys = new HashSet<>();

        for (Theatre theatre : existing) {
            existingKeys.add(
                    theatre.getName() + "|"
                            + theatre.getCity() + "|"
                            + theatre.getAddress()
            );
        }

        if (existingKeys.size() >= targetTheatres) {
            log.info("Theatre target already reached.");
            return;
        }

        String[] cities = {
                "Chennai",
                "Bengaluru",
                "Hyderabad",
                "Mumbai",
                "Pune",
                "Delhi",
                "Kochi",
                "Coimbatore"
        };

        double[][] cityCoordinates = {
                {13.0827, 80.2707},
                {12.9716, 77.5946},
                {17.3850, 78.4867},
                {19.0760, 72.8777},
                {18.5204, 73.8567},
                {28.6139, 77.2090},
                {9.9312, 76.2673},
                {11.0168, 76.9558}
        };

        String[] theatreBrands = {
                "PVR Cinemas",
                "INOX",
                "AGS Cinemas",
                "Cinepolis",
                "Miraj Cinemas",
                "SPI Cinemas",
                "Galaxy Cinemas"
        };

        String[] areas = {
                "Main Road",
                "Market Street",
                "Central Avenue",
                "Tech Park Road",
                "Mall Road",
                "Lake View Road",
                "Station Road"
        };

        Random random = new Random(42);

        List<Theatre> batch = new ArrayList<>();

        int index = 1;

        while (existingKeys.size() < targetTheatres) {

            int cityIndex = random.nextInt(cities.length);

            String city = cities[cityIndex];

            String name = theatreBrands[
                    random.nextInt(theatreBrands.length)
                    ] + " " + index;

            String address = areas[
                    random.nextInt(areas.length)
                    ] + ", Location " + index;

            String key = name + "|" + city + "|" + address;

            if (!existingKeys.add(key)) {
                index++;
                continue;
            }

            Theatre theatre = new Theatre();

            theatre.setName(name);
            theatre.setCity(city);
            theatre.setAddress(address);

            theatre.setLatitude(
                    cityCoordinates[cityIndex][0]
                            + (random.nextDouble() - 0.5) * 0.08
            );

            theatre.setLongitude(
                    cityCoordinates[cityIndex][1]
                            + (random.nextDouble() - 0.5) * 0.08
            );

            theatre.setActive(true);

            batch.add(theatre);

            if (batch.size() == BATCH_SIZE) {
                theatreRepository.saveAll(batch);
                batch.clear();
            }

            index++;
        }

        if (!batch.isEmpty()) {
            theatreRepository.saveAll(batch);
        }

        log.info(
                "Theatre seeding completed. Total theatres: {}",
                existingKeys.size()
        );
    }

    // --------------------------------------------------
    // UTILITIES
    // --------------------------------------------------

    private void sleep(long milliseconds) {

        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Benchmark seeding interrupted.",
                    exception
            );
        }
    }

    // --------------------------------------------------
    // TMDB RESPONSE DTOs
    // --------------------------------------------------

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbPage(

            @JsonProperty("page")
            int page,

            @JsonProperty("results")
            List<TmdbMovie> results,

            @JsonProperty("total_pages")
            int totalPages
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbMovie(

            @JsonProperty("id")
            int id,

            @JsonProperty("title")
            String title,

            @JsonProperty("overview")
            String overview,

            @JsonProperty("original_language")
            String originalLanguage,

            @JsonProperty("release_date")
            String releaseDate,

            @JsonProperty("genre_ids")
            List<Integer> genreIds,

            @JsonProperty("poster_path")
            String posterPath
    ) {}
}
