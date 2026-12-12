(() => {
    document.querySelectorAll("form[data-otp-form]").forEach((form) => {
        const digits = Array.from(form.querySelectorAll(".otp-digit"));
        const otpValue = form.querySelector("#otp-value");
        const error = form.querySelector("#otp-input-error");
        if (digits.length !== 6 || !otpValue || !error) return;

        const syncValue = () => {
            otpValue.value = digits.map((input) => input.value).join("");
        };

        const fillFrom = (startIndex, value) => {
            const numeric = value.replace(/\D/g, "").slice(0, digits.length - startIndex);
            for (let offset = 0; offset < digits.length - startIndex; offset += 1) {
                digits[startIndex + offset].value = numeric[offset] || "";
            }
            syncValue();
            const nextEmpty = digits.findIndex((input) => !input.value);
            digits[nextEmpty === -1 ? digits.length - 1 : nextEmpty].focus();
        };

        digits.forEach((input, index) => {
            input.addEventListener("input", () => {
                const value = input.value.replace(/\D/g, "");
                if (value.length > 1) {
                    fillFrom(index, value);
                    return;
                }
                input.value = value;
                syncValue();
                if (value && index < digits.length - 1) digits[index + 1].focus();
            });

            input.addEventListener("keydown", (event) => {
                if (event.key === "Backspace" && !input.value && index > 0) {
                    digits[index - 1].focus();
                } else if (event.key === "ArrowLeft" && index > 0) {
                    event.preventDefault();
                    digits[index - 1].focus();
                } else if (event.key === "ArrowRight" && index < digits.length - 1) {
                    event.preventDefault();
                    digits[index + 1].focus();
                }
            });

            input.addEventListener("paste", (event) => {
                const pasted = event.clipboardData?.getData("text") || "";
                if (!pasted) return;
                event.preventDefault();
                fillFrom(index, pasted);
            });
        });

        if (otpValue.value) fillFrom(0, otpValue.value);

        form.addEventListener("submit", (event) => {
            syncValue();
            if (otpValue.value.length !== digits.length) {
                event.preventDefault();
                error.hidden = false;
                const firstEmpty = digits.find((input) => !input.value);
                if (firstEmpty) firstEmpty.focus();
                return;
            }
            error.hidden = true;
        });
    });
})();
