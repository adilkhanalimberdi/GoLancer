document.addEventListener("DOMContentLoaded", () => {
    const success_toast = document.getElementById('success-toast');
    const error_toast = document.getElementById('error-toast');

    if (success_toast) {
        setTimeout(() => {
            success_toast.style.opacity = '0';
            setTimeout(() => {success_toast.remove()}, 500);
        }, 4000);
    }

    if (error_toast) {
        setTimeout(() => {
            error_toast.style.opacity = '0';
            setTimeout(() => {error_toast.remove()}, 500);
        }, 4000);
    }
})