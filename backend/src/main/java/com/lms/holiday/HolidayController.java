package com.lms.holiday;

import com.lms.common.exception.BusinessException;
import com.lms.common.exception.NotFoundException;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Holidays")
@RestController
@RequestMapping("/api/holidays")
public class HolidayController {

    public record HolidayResponse(Long id, LocalDate date, String name) {
        static HolidayResponse from(Holiday h) {
            return new HolidayResponse(h.getId(), h.getDate(), h.getName());
        }
    }

    public record CreateHolidayRequest(@NotNull LocalDate date, @NotBlank @Size(max = 100) String name) {
    }

    private final HolidayRepository holidays;
    private final Clock clock;

    public HolidayController(HolidayRepository holidays, Clock clock) {
        this.holidays = holidays;
        this.clock = clock;
    }

    @GetMapping
    public List<HolidayResponse> list(@RequestParam(required = false) Integer year) {
        int y = year != null ? year : LocalDate.now(clock).getYear();
        return holidays.findByDateBetweenOrderByDate(LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31))
                .stream().map(HolidayResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public HolidayResponse create(@Valid @RequestBody CreateHolidayRequest request) {
        if (holidays.existsByDate(request.date())) {
            throw new BusinessException("DUPLICATE_HOLIDAY", "A holiday already exists on " + request.date());
        }
        return HolidayResponse.from(holidays.save(new Holiday(request.date(), request.name().trim())));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(@PathVariable Long id) {
        Holiday holiday = holidays.findById(id).orElseThrow(() -> NotFoundException.of("Holiday", id));
        holidays.delete(holiday);
    }
}
