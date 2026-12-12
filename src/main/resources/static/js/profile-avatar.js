(() => {
    const form = document.getElementById("avatar-form");
    const trigger = document.getElementById("avatar-picker-trigger");
    const input = document.getElementById("avatar-file-input");
    const placeholder = document.getElementById("avatar-placeholder");
    const currentAvatar = document.getElementById("avatar-current");
    const preview = document.getElementById("avatar-preview");
    const fileName = document.getElementById("avatar-file-name");
    const feedback = document.getElementById("avatar-feedback");
    const error = document.getElementById("avatar-error");
    const cancel = document.getElementById("avatar-cancel");
    const save = document.getElementById("avatar-save");
    const remove = document.getElementById("avatar-delete");
    const csrf = form && form.querySelector('input[type="hidden"]');
    if (!form || !trigger || !input || !placeholder || !currentAvatar || !preview
        || !fileName || !feedback || !error || !cancel || !save || !remove || !csrf) return;

    const allowedMimeTypes = new Set(["image/jpeg", "image/png", "image/webp"]);
    const maxBytes = 10 * 1024 * 1024;
    let previewUrl = null;
    let currentAvatarUrl = currentAvatar.dataset.currentSrc || currentAvatar.getAttribute("src") || "";
    let isUploading = false;

    const releasePreview = () => {
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        previewUrl = null;
    };

    const showSavedAvatar = () => {
        releasePreview();
        preview.removeAttribute("src");
        preview.hidden = true;
        currentAvatar.hidden = !currentAvatarUrl;
        placeholder.hidden = Boolean(currentAvatarUrl);
        fileName.textContent = "";
        fileName.hidden = true;
        cancel.hidden = true;
        cancel.disabled = true;
        save.hidden = true;
        save.disabled = true;
        remove.hidden = !currentAvatarUrl;
        remove.disabled = false;
        error.textContent = "";
        error.hidden = true;
    };

    const showError = (message) => {
        error.textContent = message;
        error.hidden = false;
    };

    const sendRequest = async (method, body) => {
        const headers = { Accept: "application/json" };
        if (csrf.dataset.header && csrf.value) headers[csrf.dataset.header] = csrf.value;
        const response = await fetch(form.action, {
            method,
            headers,
            body,
            credentials: "same-origin"
        });
        const contentType = response.headers.get("content-type") || "";
        const result = contentType.includes("application/json")
            ? await response.json().catch(() => null)
            : null;
        if (!response.ok) {
            if (response.status === 401 || response.status === 403) {
                throw new Error("Phiên đăng nhập hoặc CSRF token đã hết hạn. Tải lại trang, đăng nhập lại rồi thử lần nữa.");
            }
            throw new Error(result && result.error
                ? result.error
                : `Máy chủ từ chối yêu cầu (HTTP ${response.status}). Kiểm tra log ứng dụng để biết nguyên nhân.`);
        }
        if (response.redirected && new URL(response.url).pathname.endsWith("/login")) {
            throw new Error("Phiên đăng nhập đã hết hạn. Đăng nhập lại rồi thử tải ảnh.");
        }
        if (!result) {
            throw new Error("Máy chủ không trả về JSON cho yêu cầu ảnh. Hãy kiểm tra log ứng dụng.");
        }
        return result;
    };

    const setBusy = (busy) => {
        isUploading = busy;
        trigger.disabled = busy;
        input.disabled = busy;
        cancel.disabled = busy;
        save.disabled = busy || !input.files || input.files.length === 0;
        remove.disabled = busy;
    };

    const applySavedResult = (result) => {
        currentAvatarUrl = result.avatarUrl || "";
        currentAvatar.dataset.currentSrc = currentAvatarUrl;
        if (currentAvatarUrl) currentAvatar.src = currentAvatarUrl;
        const headerAvatar = document.getElementById("header-avatar-image");
        const headerFallback = document.getElementById("header-avatar-fallback");
        if (currentAvatarUrl && headerAvatar) {
            headerAvatar.src = currentAvatarUrl;
        } else if (currentAvatarUrl && headerFallback) {
            const image = document.createElement("img");
            image.id = "header-avatar-image";
            image.className = "user-avatar user-avatar-image";
            image.alt = "";
            image.src = currentAvatarUrl;
            headerFallback.before(image);
            headerFallback.hidden = true;
        } else if (!currentAvatarUrl && headerAvatar && headerFallback) {
            headerAvatar.remove();
            headerFallback.hidden = false;
        }
        input.value = "";
        showSavedAvatar();
        feedback.textContent = result.warning || result.message || "Ảnh đại diện đã được cập nhật.";
    };

    trigger.addEventListener("click", () => {
        if (!isUploading) input.click();
    });

    input.addEventListener("change", () => {
        const file = input.files && input.files[0];
        if (!file) return;

        let validationMessage = "";
        if (file.size === 0) {
            validationMessage = "Tệp ảnh đang rỗng. Hãy chọn một ảnh khác.";
        } else if (!allowedMimeTypes.has(file.type)) {
            validationMessage = "Chỉ hỗ trợ ảnh JPG, JPEG, PNG hoặc WEBP.";
        } else if (file.size > maxBytes) {
            validationMessage = "Ảnh phải có dung lượng tối đa 10 MB.";
        }

        if (validationMessage) {
            input.value = "";
            showSavedAvatar();
            showError(validationMessage);
            return;
        }

        releasePreview();
        previewUrl = URL.createObjectURL(file);
        preview.src = previewUrl;
        preview.hidden = false;
        currentAvatar.hidden = true;
        placeholder.hidden = true;
        fileName.textContent = `${file.name} · ${(file.size / (1024 * 1024)).toFixed(2)} MB`;
        fileName.hidden = false;
        cancel.hidden = false;
        cancel.disabled = false;
        save.hidden = false;
        save.disabled = false;
        remove.hidden = true;
        error.textContent = "";
        error.hidden = true;
        feedback.textContent = "Xem trước ảnh mới. Bấm Lưu ảnh để tải lên Cloudinary.";
    });

    cancel.addEventListener("click", () => {
        if (isUploading) return;
        input.value = "";
        showSavedAvatar();
        feedback.textContent = "Đã hủy thay đổi ảnh.";
    });

    save.addEventListener("click", async () => {
        if (isUploading || !input.files || input.files.length === 0) return;
        const formData = new FormData(form);
        setBusy(true);
        feedback.textContent = "Đang tải ảnh lên Cloudinary…";
        error.textContent = "";
        error.hidden = true;
        try {
            const result = await sendRequest("POST", formData);
            applySavedResult(result);
        } catch (requestError) {
            showError(requestError.message);
        } finally {
            setBusy(false);
        }
    });

    remove.addEventListener("click", async () => {
        if (isUploading || !currentAvatarUrl) return;
        if (!window.confirm("Bạn có chắc muốn xóa ảnh đại diện?")) return;
        setBusy(true);
        feedback.textContent = "Đang xóa ảnh đại diện…";
        error.textContent = "";
        error.hidden = true;
        try {
            const result = await sendRequest("DELETE");
            applySavedResult(result);
        } catch (requestError) {
            showError(requestError.message);
        } finally {
            setBusy(false);
        }
    });

    showSavedAvatar();
    window.addEventListener("pagehide", releasePreview);
})();
