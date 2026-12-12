(() => {
    const input = document.getElementById("product-image-input");
    const preview = document.getElementById("product-image-preview");
    const thumbnail = document.getElementById("product-image-thumbnail");
    const fileIcon = document.getElementById("product-file-icon");
    const fileName = document.getElementById("product-image-name");
    const fileSize = document.getElementById("product-image-size");
    const error = document.getElementById("product-image-error");
    const clearButton = document.getElementById("product-image-clear");
    const currentImage = document.getElementById("current-product-image");
    if (!input || !preview || !thumbnail || !fileIcon || !fileName || !fileSize || !error || !clearButton) return;

    const maxSize = 10 * 1024 * 1024;
    let previewUrl = null;

    const clearPreviewUrl = () => {
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        previewUrl = null;
    };

    input.addEventListener("change", () => {
        clearPreviewUrl();
        const file = input.files && input.files[0];
        if (!file) {
            preview.hidden = true;
            thumbnail.hidden = true;
            error.hidden = true;
            input.setCustomValidity("");
            if (currentImage) currentImage.hidden = false;
            return;
        }

        if (currentImage) currentImage.hidden = true;
        fileName.textContent = file.name;
        fileSize.textContent = `${(file.size / (1024 * 1024)).toFixed(2)} MB`;
        preview.hidden = false;
        thumbnail.hidden = true;
        fileIcon.hidden = false;

        let validationMessage = "";
        if (!file.type.startsWith("image/")) {
            validationMessage = "Choose a valid image file.";
        } else if (file.size > maxSize) {
            validationMessage = "Image must be 10 MB or smaller.";
        }
        input.setCustomValidity(validationMessage);
        error.textContent = validationMessage;
        error.hidden = !validationMessage;

        if (!validationMessage) {
            previewUrl = URL.createObjectURL(file);
            thumbnail.src = previewUrl;
            thumbnail.hidden = false;
            fileIcon.hidden = true;
        }
    });

    input.form.addEventListener("submit", (event) => {
        if (!input.validity.customError) return;
        event.preventDefault();
        input.reportValidity();
    });

    clearButton.addEventListener("click", () => {
        clearPreviewUrl();
        input.value = "";
        input.setCustomValidity("");
        thumbnail.removeAttribute("src");
        thumbnail.hidden = true;
        fileIcon.hidden = false;
        preview.hidden = true;
        error.hidden = true;
        if (currentImage) currentImage.hidden = false;
    });
})();
