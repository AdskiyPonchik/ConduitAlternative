package de.conduit.images;

import de.conduit.articles.exception.ArticleNotFoundException;
import de.conduit.images.exception.ImageAccessDeniedException;
import de.conduit.images.exception.ImageLimitReachedException;
import de.conduit.images.exception.ImageNotFoundException;
import de.conduit.images.exception.ImageTooLargeException;
import de.conduit.images.exception.ImageUserNotFoundException;
import de.conduit.images.exception.InvalidImageException;
import de.conduit.users.exception.ProfileNotFoundException;
import de.conduit.web.ApiExceptionHandler;
import de.conduit.web.ErrorResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice(assignableTypes = ImageController.class)
public class ImageExceptionHandler extends ApiExceptionHandler {

    @ExceptionHandler(InvalidImageException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse invalidImage(InvalidImageException exception) {
        return error(exception.getMessage());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse missingFile() {
        return error("The form must contain a file field named \"file\"");
    }

    @ExceptionHandler(ImageUserNotFoundException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse missingUser(ImageUserNotFoundException exception) {
        return error(exception.getMessage());
    }

    @ExceptionHandler(ImageAccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse forbidden(ImageAccessDeniedException exception) {
        return error(exception.getMessage());
    }

    @ExceptionHandler({ImageNotFoundException.class, ArticleNotFoundException.class, ProfileNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse notFound(RuntimeException exception) {
        return error(exception.getMessage());
    }

    /**
     * An address that is not a UUID cannot name an image.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse invalidId() {
        return error("Image not found");
    }

    @ExceptionHandler(ImageLimitReachedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse limitReached(ImageLimitReachedException exception) {
        return error(exception.getMessage());
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse concurrentChange() {
        return error("The image was changed by another request. Reload the page and try again.");
    }

    /**
     * Raised by the servlet container, before the file reaches {@link ImageService}.
     */
    @ExceptionHandler({MaxUploadSizeExceededException.class, ImageTooLargeException.class})
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    public ErrorResponse tooLarge() {
        return error("The image must not be larger than 2 MB");
    }
}
