package com.bookit.backend.controller;

import com.bookit.backend.config.AppConstants;
import com.bookit.backend.payload.movie.MovieRequest;
import com.bookit.backend.payload.movie.MovieResponse;
import com.bookit.backend.payload.PageResponse;
import com.bookit.backend.service.MovieService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1")
@Slf4j
public class MovieController {

    @Autowired
    private MovieService movieService;

    @Autowired
    private ModelMapper modelMapper;

    // Admin Operations

    @PostMapping("/movies")
    public ResponseEntity<MovieResponse> addMovie(@RequestBody MovieRequest movieRequest) {
        MovieResponse movieResponse = movieService.addMovie(movieRequest);
        return new ResponseEntity<>(movieResponse, HttpStatus.CREATED);
    }

    @PutMapping("/movies/{movieId}")
    public ResponseEntity<MovieResponse> updateMovie(
            @RequestBody MovieRequest movieRequest,
            @PathVariable UUID movieId) {
        MovieResponse movieResponse = movieService.updateMovie(movieRequest, movieId);
        return new ResponseEntity<>(movieResponse, HttpStatus.OK);
    }

    @DeleteMapping("/movies/{movieId}")
    public ResponseEntity<MovieResponse> deleteMovie(@PathVariable UUID movieId) {
        MovieResponse movieResponse = movieService.deleteMovie(movieId);
        return new ResponseEntity<>(movieResponse, HttpStatus.OK);
    }

    // Customer operations

    @GetMapping("/movies")
    public ResponseEntity<PageResponse<MovieResponse>> getAllMovies(

            @RequestParam(
                    name = "pageNumber",
                    defaultValue = AppConstants.PAGE_NUMBER
            )
            @Min(value = 0, message = "Page number cannot be negative")
            Integer pageNumber,

            @RequestParam(
                    name = "pageSize",
                    defaultValue = AppConstants.PAGE_SIZE
            )
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 50, message = "Page size cannot exceed 50")
            Integer pageSize,

            @RequestParam(
                    name = "sortBy",
                    defaultValue = "title"
            )
            String sortBy,

            @RequestParam(
                    name = "sortOrder",
                    defaultValue = AppConstants.SORT_DIR
            )
            String sortOrder
    ) {

        PageResponse<MovieResponse> movieResponse =
                movieService.getAllMovies(
                        pageNumber,
                        pageSize,
                        sortBy,
                        sortOrder
                );

        return new ResponseEntity<>(movieResponse, HttpStatus.OK);
    }

    @GetMapping("/movies/{movieId}")
    public ResponseEntity<MovieResponse> getMovieDetails(@PathVariable UUID movieId) {
        MovieResponse movieResponse = movieService.getMovieDetails(movieId);
        return new ResponseEntity<>(movieResponse, HttpStatus.OK);
    }
}
