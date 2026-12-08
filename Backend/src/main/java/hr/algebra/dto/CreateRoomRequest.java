package hr.algebra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record CreateRoomRequest(
        @NotNull Long hostId,
        @NotNull @Future Instant startTime,
        @NotNull @Min(15) @Max(240) Integer durationMinutes,
        Long subjectId,
        @JsonProperty("isPrivate") Boolean isPrivate,
        // G3FR-371: friends to invite (optional)
        List<Long> inviteeIds
) {}
