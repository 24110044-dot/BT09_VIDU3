package com.example.vidu3.controller;

import com.example.vidu3.dto.ProfileAvatarResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class ProductUploadExceptionHandler {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object handleMaxUploadSize(HttpServletRequest request, RedirectAttributes redirect) {
        if ("/profile/avatar".equals(request.getRequestURI())) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new ProfileAvatarResponse(null, null, null, "Ảnh phải có dung lượng tối đa 10 MB."));
        }
        redirect.addFlashAttribute("error", "Product image must be 10 MB or smaller.");
        String requestUri = request.getRequestURI();
        if (requestUri.matches(".*/products/edit/\\d+")) {
            return "redirect:" + requestUri;
        }
        return "redirect:/products/create";
    }
}
