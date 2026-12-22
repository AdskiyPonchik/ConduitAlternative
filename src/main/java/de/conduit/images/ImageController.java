package de.conduit.images;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

import static de.conduit.security.JwtPrincipals.actorId;

@RestController
@RequestMapping("/api/images")
@Tag(name = "Images")
public class ImageController {
    private final ImageService images;

    public ImageController(ImageService images) {
        this.images = images;
    }

    @GetMapping({"/{id}", "/{id}/"})
    @Operation(summary = "Get an uploaded image")
    public ResponseEntity<byte[]> get(@PathVariable("id") UUID id) {
        Image image = images.get(id);
        // The content of an address never changes, but a deleted image should not stay cached for long.
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .body(image.getContent());
    }

    @PostMapping(path = {"", "/"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload and set your profile picture")
    @SecurityRequirement(name = "tokenAuth")
    public ImageEnvelope uploadProfileImage(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file
    ) throws IOException {
        return new ImageEnvelope(images.uploadProfileImage(actorId(jwt), file.getBytes()));
    }

    @PostMapping(path = {"/articles/{slug}", "/articles/{slug}/"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Attach an image to an article")
    @SecurityRequirement(name = "tokenAuth")
    public ImageEnvelope uploadArticleImage(
            @PathVariable("slug") String slug,
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file
    ) throws IOException {
        return new ImageEnvelope(images.uploadArticleImage(actorId(jwt), slug, file.getBytes()));
    }

    @DeleteMapping({"/{id}", "/{id}/"})
    @Operation(summary = "Delete an article image")
    @SecurityRequirement(name = "tokenAuth")
    public void deleteArticleImage(@PathVariable("id") UUID id, @AuthenticationPrincipal Jwt jwt) {
        images.deleteArticleImage(actorId(jwt), id);
    }

    @DeleteMapping({"/profiles/{username}", "/profiles/{username}/"})
    @Operation(summary = "Remove a user's profile picture (administrators only)")
    @SecurityRequirement(name = "tokenAuth")
    public void deleteProfileImage(
            @PathVariable("username") String username,
            @AuthenticationPrincipal Jwt jwt
    ) {
        images.deleteProfileImage(actorId(jwt), username);
    }

    public record ImageEnvelope(String image) {
    }
}
