package com.fitsync.social.web;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.application.BlockUserCommand;
import com.fitsync.social.application.BlockView;
import com.fitsync.social.application.GetBlocksHandler;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-19: blocking other clients. Clients only; each sees only their own list. */
@RestController
@RequestMapping("/api/v1/blocks")
@PreAuthorize("hasRole('CLIENT')")
class BlockController {

    private final CommandDispatcher commands;
    private final GetBlocksHandler getBlocks;

    BlockController(CommandDispatcher commands, GetBlocksHandler getBlocks) {
        this.commands = commands;
        this.getBlocks = getBlocks;
    }

    @GetMapping
    List<BlockView> list(@AuthenticationPrincipal Jwt token) {
        return getBlocks.handle(userId(token));
    }

    /** {@code PUT /api/v1/blocks/{userId}}: blocks them (again is fine); 204. */
    @PutMapping("/{otherId}")
    ResponseEntity<?> block(@AuthenticationPrincipal Jwt token, @PathVariable UUID otherId) {
        return answer(commands.dispatch(new BlockUserCommand(userId(token), otherId, true)));
    }

    /** {@code DELETE /api/v1/blocks/{userId}}: lifts the block; 204. */
    @DeleteMapping("/{otherId}")
    ResponseEntity<?> unblock(@AuthenticationPrincipal Jwt token, @PathVariable UUID otherId) {
        return answer(commands.dispatch(new BlockUserCommand(userId(token), otherId, false)));
    }

    private static ResponseEntity<?> answer(Result<Boolean> result) {
        return switch (result) {
            case Result.Success<Boolean> ignored -> ResponseEntity.noContent().build();
            case Result.Failure<Boolean>(DomainError error) -> SocialProblems.toResponse(error);
        };
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
