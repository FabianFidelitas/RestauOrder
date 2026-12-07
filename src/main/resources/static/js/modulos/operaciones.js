(() => {
    const formularioPago = document.getElementById('formPago');
    if (formularioPago) {
        const monto = document.getElementById('montoPago');
        const propina = document.getElementById('propinaPago');
        const guardar = document.getElementById('guardarPago');
        const validarMonto = () => {
            const valor = Number(monto.value);
            const maximo = Number(monto.max);
            monto.setCustomValidity(!Number.isFinite(valor) || valor <= 0
                ? window.roText["ui.el.monto.debe.ser.mayor.que.cero"]
                : (Number.isFinite(maximo) && valor > maximo
                    ? window.roText["ui.el.monto.no.puede.superar.el.saldo.pendiente"] : ''));
            const valorPropina = Number(propina.value);
            propina.setCustomValidity(!Number.isFinite(valorPropina) || valorPropina < 0
                ? window.roText["ui.la.propina.no.puede.ser.negativa"] : '');
        };
        [monto, propina].forEach(campo => campo.addEventListener('input', validarMonto));
        formularioPago.addEventListener('submit', event => {
            validarMonto();
            if (!formularioPago.reportValidity()) {
                event.preventDefault();
                return;
            }
            if (guardar) {
                guardar.disabled = true;
                guardar.textContent = window.roText["ui.registrando"];
            }
        });
    }
})();
