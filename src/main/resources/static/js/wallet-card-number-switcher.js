document.addEventListener('DOMContentLoaded', () => {
    const cardNumberSwitcher = document.getElementById('walletCardNumberSwitcher');
    const walletCardNumber = document.getElementById('walletCardNumber');
    const walletHiddenCardNumber = document.getElementById('walletHiddenCardNumber');

    cardNumberSwitcher.addEventListener('click', () => {
        if (cardNumberSwitcher.textContent === 'See') {
            cardNumberSwitcher.textContent = 'Hide';
            walletCardNumber.classList.remove('hidden');
            walletHiddenCardNumber.classList.add('hidden');
        } else {
            cardNumberSwitcher.textContent = 'See';
            walletCardNumber.classList.add('hidden');
            walletHiddenCardNumber.classList.remove('hidden');
        }
    });
});