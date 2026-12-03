import { apiFetch } from "./api.js";
import { AUTH_CHANGED_EVENT, obtenerPermisos } from "./auth.js";
import { cargarEventos } from "./event.js";
import {
    escaparHtml,
    obtenerTituloError,
    obtenerListaErrores,
    agregarDetalleErrores
} from "./utils.js";

const btnAdmin = document.getElementById("btnAdmin");
const panelAdmin = document.getElementById("panelAdmin");
const cerrarPanelAdmin = document.getElementById("cerrarPanelAdmin");

const btnVerDashboard = document.getElementById("btnVerDashboard");
const btnCerrarDashboard = document.getElementById("btnCerrarDashboard");
const dashboardAdmin = document.getElementById("dashboardAdmin");
const dashboardAdminContenido = document.getElementById("dashboardAdminContenido");

const listaAdminEventos = document.getElementById("listaAdminEventos");
const detalleAdminEvento = document.getElementById("detalleAdminEvento");

const btnCrearEvento = document.getElementById("btnCrearEvento");
const btnCerrarCrearEvento = document.getElementById("btnCerrarCrearEvento");
const btnCancelarCrearEvento = document.getElementById("btnCancelarCrearEvento");

const formCrearEvento = document.getElementById("crearEventoForm");
const formCrearEventoContainer = document.getElementById("formCrearEvento");
const mensajeCrearEvento = document.getElementById("mensajeCrearEvento");

const btnGuardarEvento = document.getElementById("btnGuardarEvento");

const eventoNombre = document.getElementById("eventoNombre");
const eventoDescripcion = document.getElementById("eventoDescripcion");
const eventoUbicacion = document.getElementById("eventoUbicacion");
const eventoFechaInicio = document.getElementById("eventoFechaInicio");
const eventoFechaFin = document.getElementById("eventoFechaFin");
const eventoMaxBoletos = document.getElementById("eventoMaxBoletos");

let adminInitDone = false;
let puedeAdministrar = false;
let eventoAdminActualId = null;

/* Claves de confirmación pendientes (doble clic, revierten a los 6s). */
const confirmacionesAdmin = new Map();

/*
 * Patrón de confirmación en 2 clics (igual que el pago):
 * primer clic arma, segundo ejecuta. Devuelve true si ya estaba armado.
 */
function confirmarAccionAdmin(clave, boton, textoConfirmar) {
    if (confirmacionesAdmin.has(clave)) {
        confirmacionesAdmin.delete(clave);
        return true;
    }

    confirmacionesAdmin.set(clave, true);

    const textoOriginal = boton?.textContent;

    if (boton) boton.textContent = textoConfirmar;

    setTimeout(() => {
        if (!confirmacionesAdmin.delete(clave)) return;
        if (boton?.isConnected && textoOriginal !== undefined) {
            boton.textContent = textoOriginal;
        }
    }, 6000);

    return false;
}

export function initAdmin() {
    if (adminInitDone) return;
    adminInitDone = true;

    btnAdmin?.addEventListener("click", mostrarPanelAdmin);
    cerrarPanelAdmin?.addEventListener("click", ocultarAdmin);

    btnVerDashboard?.addEventListener("click", mostrarDashboardAdmin);
    btnCerrarDashboard?.addEventListener("click", cerrarDashboardAdmin);

    listaAdminEventos?.addEventListener("click", manejarClickEvento);

    btnCrearEvento?.addEventListener("click", mostrarFormularioCrearEvento);

    btnCerrarCrearEvento?.addEventListener("click", ocultarFormularioCrearEvento);
    btnCancelarCrearEvento?.addEventListener("click", ocultarFormularioCrearEvento);
    formCrearEvento?.addEventListener("submit", manejarCrearEvento);

    window.addEventListener(AUTH_CHANGED_EVENT, manejarCambioAutenticacion);

    ocultarAdmin();
}

function mostrarFormularioCrearEvento() {
    dashboardAdmin?.classList.add("hidden");
    formCrearEventoContainer?.classList.remove("hidden");

    detalleAdminEvento?.classList.add("hidden");

    listaAdminEventos?.classList.add("hidden");

    limpiarFormularioCrearEvento();

    formCrearEventoContainer?.scrollIntoView({
        behavior: "smooth",
        block: "start"
    });
}

function ocultarFormularioCrearEvento() {
    formCrearEventoContainer?.classList.add("hidden");

    listaAdminEventos?.classList.remove("hidden");

    limpiarMensajeCrearEvento();
}

function limpiarFormularioCrearEvento() {
    formCrearEvento?.reset();

    if (eventoMaxBoletos) {
        eventoMaxBoletos.value = "5";
    }

    limpiarMensajeCrearEvento();
}

function limpiarMensajeCrearEvento() {
    if (!mensajeCrearEvento) return;

    mensajeCrearEvento.innerHTML = "";
    mensajeCrearEvento.classList.add("hidden");
}

async function manejarCrearEvento(event) {
    event.preventDefault();

    limpiarMensajeCrearEvento();

    // Sin validación nativa del navegador (el form ya tiene `novalidate`):
    // el backend es la única fuente de verdad y sus errores se muestran abajo.
    const datos = obtenerDatosFormularioEvento();

    if (!validarFechasEvento(datos)) {
        return;
    }

    setBotonCrearEventoLoading(true);

    try {
        const respuesta = await apiFetch("/admin/eventos/crear", {
            method: "POST",
            auth: true,
            body: datos
        });

        await cargarEventosAdmin();
        await cargarEventos();

        ocultarFormularioCrearEvento();

        // Llevar al admin directo al detalle del evento recién creado.
        if (respuesta?.id) {
            await cargarDetalleEventoAdmin(respuesta.id);
        }

    } catch (error) {
        mostrarErrorCrearEvento(error);

    } finally {
        setBotonCrearEventoLoading(false);
    }
}

function obtenerDatosFormularioEvento() {
    return {
        nombre: eventoNombre.value.trim(),
        descripcion: eventoDescripcion.value.trim(),
        ubicacion: eventoUbicacion.value.trim(),
        // `|| null` para que el backend responda @NotNull ("es obligatoria")
        // en vez de un error técnico de deserialización de Jackson.
        fechaInicio: eventoFechaInicio.value || null,
        fechaFin: eventoFechaFin.value || null,
        maxBoletosPorUsuario: Number(eventoMaxBoletos.value)
    };
}

function validarFechasEvento(datos) {
    // Si falta alguna fecha, que lo reporte el backend (@NotNull).
    if (!datos.fechaInicio || !datos.fechaFin) return true;

    const inicio = new Date(datos.fechaInicio);
    const fin = new Date(datos.fechaFin);

    if (Number.isNaN(inicio.getTime()) || Number.isNaN(fin.getTime())) {
        mostrarMensajeCrearEvento(
            "Las fechas del evento no son válidas.",
            true
        );

        return false;
    }

    if (fin <= inicio) {
        mostrarMensajeCrearEvento(
            "La fecha de fin debe ser posterior a la fecha de inicio.",
            true
        );

        return false;
    }

    return true;
}

function setBotonCrearEventoLoading(loading) {
    if (!btnGuardarEvento) return;

    btnGuardarEvento.disabled = loading;

    btnGuardarEvento.textContent = loading
        ? "Creando..."
        : "Crear evento";
}

function mostrarMensajeCrearEvento(mensaje, esError = false) {
    if (!mensajeCrearEvento) return;

    mensajeCrearEvento.textContent = mensaje;

    mensajeCrearEvento.classList.remove(
        "hidden",
        "admin-form-message-error",
        "admin-form-message-success"
    );

    mensajeCrearEvento.classList.add(
        esError
            ? "admin-form-message-error"
            : "admin-form-message-success"
    );
}

function mostrarErrorCrearEvento(error) {
    if (!mensajeCrearEvento) return;

    const titulo = obtenerTituloError("No fue posible crear el evento.");

    const errores = obtenerListaErrores(error?.data);

    mensajeCrearEvento.innerHTML = "";

    const tituloElemento = document.createElement("strong");
    tituloElemento.textContent = titulo;

    mensajeCrearEvento.appendChild(tituloElemento);

    agregarDetalleErrores(
        mensajeCrearEvento,
        errores,
        "admin-error-list"
    );

    mensajeCrearEvento.classList.remove(
        "hidden",
        "admin-form-message-success"
    );

    mensajeCrearEvento.classList.add(
        "admin-form-message-error"
    );
}

function manejarCambioAutenticacion(event) {
    const permisos = event.detail?.permisos ?? obtenerPermisos(event.detail?.usuario);

    puedeAdministrar = event.detail?.autenticado === true && permisos.puedeAdministrar === true;

    if (!puedeAdministrar) {
        ocultarAdmin();
    }
}

function ocultarAdmin() {
    dashboardAdmin?.classList.add("hidden");
    panelAdmin?.classList.add("hidden");
}

async function mostrarPanelAdmin() {
    if (!puedeAdministrar) return;

    if (dashboardAdmin && !dashboardAdmin.classList.contains("hidden")) {
        cerrarDashboardAdmin();
    }

    panelAdmin?.classList.remove("hidden");

    await cargarEventosAdmin();

    panelAdmin?.scrollIntoView({
        behavior: "smooth",
        block: "start"
    });
}

async function cargarEventosAdmin() {
    if (!listaAdminEventos) return;

    listaAdminEventos.innerHTML = `
        <div class="admin-message">
            <p>Cargando eventos...</p>
        </div>
    `;

    try {
        const eventos = await apiFetch("/admin/eventos/obtener", {
            auth: true
        });

        renderizarEventosAdmin(eventos);

    } catch (error) {
        mostrarErrorEventos(error);
    }
}

function renderizarEventosAdmin(eventos) {
    if (!listaAdminEventos) return;

    if (!Array.isArray(eventos) || eventos.length === 0) {
        listaAdminEventos.innerHTML = `
            <div class="admin-message">
                <h4>No hay eventos registrados</h4>
                <p>
                    Crea tu primer evento para comenzar a configurar
                    la venta de boletos.
                </p>
            </div>
        `;

        return;
    }

    listaAdminEventos.innerHTML = eventos
        .map(crearTarjetaEvento)
        .join("");
}

function manejarClickEvento(event) {
    const boton = event.target.closest("[data-admin-evento-id]");

    if (!boton) return;

    const eventoId = boton.dataset.adminEventoId;

    if (!eventoId) return;

    cargarDetalleEventoAdmin(eventoId);
}

async function cargarDetalleEventoAdmin(eventoId) {
    if (!detalleAdminEvento) return;

    eventoAdminActualId = eventoId;

    detalleAdminEvento.classList.remove("hidden");

    detalleAdminEvento.innerHTML = `
        <div class="admin-message">
            <p>Cargando información del evento...</p>
        </div>
    `;

    try {
        const evento = await apiFetch(`/admin/eventos/${eventoId}/obtener`, {
            auth: true
        });

        renderizarDetalleEventoAdmin(evento);

        detalleAdminEvento?.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });

    } catch (error) {
        mostrarErrorDetalleEvento(error);
    }
}

function renderizarDetalleEventoAdmin(evento) {
    if (!detalleAdminEvento) return;

    const tiposBoleto = Array.isArray(evento.tiposBoleto)
        ? evento.tiposBoleto
        : [];

    detalleAdminEvento.innerHTML = `
        <div class="admin-detail-header">
            <div>
                <span class="eyebrow">DETALLE DEL EVENTO</span>

                <div class="admin-event-title">
                    <h3>${escaparHtml(evento.nombre)}</h3>

                    <span class="admin-event-status status-${escaparHtml(String(evento.estado || "").toLowerCase())}">
                        ${escaparHtml(evento.estado)}
                    </span>
                </div>
            </div>

            <button
                type="button"
                class="btn btn-outline"
                id="btnCerrarDetalleAdmin"
            >
                Cerrar
            </button>
        </div>

        <div class="admin-detail-info">

            <div class="admin-detail-field">
                <span>Descripción</span>
                <p>${escaparHtml(evento.descripcion)}</p>
            </div>

            <div class="admin-detail-field">
                <span>Ubicación</span>
                <p>${escaparHtml(evento.ubicacion)}</p>
            </div>

            <div class="admin-detail-field">
                <span>Fecha de inicio</span>
                <p>${escaparHtml(formatearFecha(evento.fechaInicio))}</p>
            </div>

            <div class="admin-detail-field">
                <span>Fecha de fin</span>
                <p>${escaparHtml(formatearFecha(evento.fechaFin))}</p>
            </div>

            <div class="admin-detail-field">
                <span>Máximo de boletos por usuario</span>
                <p>${evento.maxBoletosPorUsuario}</p>
            </div>

        </div>

        <div class="admin-detail-actions">
            ${
                evento.estado === "BORRADOR"
                    ? `
                        <button
                            type="button"
                            class="btn btn-primary"
                            id="btnPublicarEvento"
                        >
                            Publicar evento
                        </button>

                        <button
                            type="button"
                            class="btn btn-outline"
                            id="btnEliminarBorrador"
                        >
                            Eliminar borrador
                        </button>
                    `
                    : ""
            }

            ${
                evento.estado === "PUBLICADO"
                    ? `
                        <button
                            type="button"
                            class="btn btn-outline"
                            id="btnCancelarEvento"
                        >
                            Cancelar evento
                        </button>
                    `
                    : ""
            }
        </div>

        <div class="admin-detail-section">
            <div class="admin-detail-section-header">
                <div>
                    <span class="eyebrow">BOLETOS</span>
                    <h4>Tipos de boleto</h4>
                </div>

                ${
                    evento.estado === "BORRADOR"
                        ? `
                            <button
                                type="button"
                                class="btn btn-primary"
                                id="btnAgregarTipoBoleto"
                            >
                                + Agregar tipo
                            </button>
                        `
                        : ""
                }
            </div>

            ${
                tiposBoleto.length > 0
                    ? crearTiposBoletoHtml(tiposBoleto)
                    : `
                        <div class="admin-message">
                            <p>
                                Este evento todavía no tiene tipos de boleto.
                            </p>
                        </div>
                    `
            }

            ${
                evento.estado === "BORRADOR"
                    ? `
                        <div
                            id="formAgregarTipoBoleto"
                            class="admin-form-container hidden"
                        >
                            <div class="admin-detail-header">
                                <div>
                                    <span class="eyebrow">
                                        NUEVO TIPO
                                    </span>

                                    <h4>
                                        Agregar tipo de boleto
                                    </h4>
                                </div>
                            </div>

                            <form
                                id="agregarTipoBoletoForm"
                                novalidate
                            >
                                <div class="admin-form-grid">

                                    <div class="admin-form-group">
                                        <label for="tipoBoletoNombre">
                                            Nombre
                                        </label>

                                        <input
                                            id="tipoBoletoNombre"
                                            name="nombre"
                                            type="text"
                                            maxlength="100"
                                            required
                                        >
                                    </div>

                                    <div class="admin-form-group">
                                        <label for="tipoBoletoPrecio">
                                            Precio
                                        </label>

                                        <input
                                            id="tipoBoletoPrecio"
                                            name="precio"
                                            type="number"
                                            min="0.01"
                                            step="0.01"
                                            required
                                        >
                                    </div>

                                    <div class="admin-form-group">
                                        <label for="tipoBoletoCantidad">
                                            Cantidad
                                        </label>

                                        <input
                                            id="tipoBoletoCantidad"
                                            name="cantidadTotal"
                                            type="number"
                                            min="1"
                                            step="1"
                                            required
                                        >
                                    </div>

                                </div>

                                <div
                                    id="mensajeAgregarTipoBoleto"
                                    class="admin-form-message hidden"
                                    aria-live="polite"
                                ></div>

                                <div class="admin-form-actions">

                                    <button
                                        id="btnCancelarAgregarTipo"
                                        class="btn btn-outline"
                                        type="button"
                                    >
                                        Cancelar
                                    </button>

                                    <button
                                        id="btnGuardarTipoBoleto"
                                        class="btn btn-primary"
                                        type="submit"
                                    >
                                        Agregar tipo
                                    </button>

                                </div>
                            </form>
                        </div>
                    `
                    : ""
            }
        </div>
    `;

    document
        .getElementById("btnCerrarDetalleAdmin")
        ?.addEventListener("click", cerrarDetalleEventoAdmin);

    document
        .getElementById("btnPublicarEvento")
        ?.addEventListener("click", publicarEventoAdmin);

    document
        .getElementById("btnEliminarBorrador")
        ?.addEventListener("click", eliminarBorradorAdmin);

    document
        .getElementById("btnCancelarEvento")
        ?.addEventListener("click", mostrarConfirmacionCancelarEvento);

    document
        .getElementById("btnAgregarTipoBoleto")
        ?.addEventListener("click", mostrarFormularioAgregarTipo);

    document
        .getElementById("btnCancelarAgregarTipo")
        ?.addEventListener("click", ocultarFormularioAgregarTipo);

    document
        .getElementById("agregarTipoBoletoForm")
        ?.addEventListener("submit", manejarAgregarTipoBoleto);
}

function mostrarConfirmacionCancelarEvento() {
    const acciones =
        detalleAdminEvento?.querySelector(".admin-detail-actions");

    if (!acciones) return;

    if (document.getElementById("confirmacionCancelarEvento")) {
        return;
    }

    const confirmacion = document.createElement("div");

    confirmacion.id = "confirmacionCancelarEvento";
    confirmacion.className = "admin-message admin-message-error";

    confirmacion.innerHTML = `
        <p>
            <strong>¿Cancelar este evento?</strong>
        </p>

        <p>
            Esta acción invalidará los boletos activos
            y cancelará las reservas pendientes.
        </p>

        <div class="admin-form-actions">
            <button
                type="button"
                class="btn btn-outline"
                id="btnNoCancelarEvento"
            >
                No, volver
            </button>

            <button
                type="button"
                class="btn btn-primary"
                id="btnConfirmarCancelarEvento"
            >
                Sí, cancelar evento
            </button>
        </div>
    `;

    acciones.insertAdjacentElement(
        "afterend",
        confirmacion
    );

    document
        .getElementById("btnNoCancelarEvento")
        ?.addEventListener(
            "click",
            ocultarConfirmacionCancelarEvento
        );

    document
        .getElementById("btnConfirmarCancelarEvento")
        ?.addEventListener(
            "click",
            cancelarEventoAdmin
        );
}

function ocultarConfirmacionCancelarEvento() {
    document
        .getElementById("confirmacionCancelarEvento")
        ?.remove();
}

async function cancelarEventoAdmin() {
    if (!eventoAdminActualId) return;

    const boton = document.getElementById("btnCancelarEvento");

    if (!boton) return;

    boton.disabled = true;
    boton.textContent = "Cancelando...";

    try {

        await apiFetch(
            `/admin/eventos/${eventoAdminActualId}/cancelar`,
            {
                method: "POST",
                auth: true
            }
        );

        await cargarEventosAdmin();
        await cargarEventos();

        await cargarDetalleEventoAdmin(eventoAdminActualId);

    } catch (error) {

        mostrarErrorAccionEvento(
            error,
            "No fue posible cancelar el evento."
        );

        boton.disabled = false;
        boton.textContent = "Cancelar evento";
    }
}

async function publicarEventoAdmin() {
    if (!eventoAdminActualId) return;

    const boton = document.getElementById("btnPublicarEvento");

    if (!boton) return;

    if (!confirmarAccionAdmin(`publicar-${eventoAdminActualId}`, boton, "⚠ Confirmar publicación")) {
        return;
    }

    boton.disabled = true;
    boton.textContent = "Publicando...";

    try {

        await apiFetch(
            `/admin/eventos/${eventoAdminActualId}/publicar`,
            {
                method: "POST",
                auth: true
            }
        );

        await cargarEventosAdmin();
        await cargarEventos();

        await cargarDetalleEventoAdmin(eventoAdminActualId);

    } catch (error) {

        mostrarErrorAccionEvento(
            error,
            "No fue posible publicar el evento."
        );

        boton.disabled = false;
        boton.textContent = "Publicar evento";
    }
}

async function eliminarBorradorAdmin() {
    if (!eventoAdminActualId) return;

    const boton = document.getElementById("btnEliminarBorrador");

    if (!boton) return;

    // El borrador se elimina de forma definitiva: se exige confirmación.
    if (!confirmarAccionAdmin(`eliminar-${eventoAdminActualId}`, boton, "⚠ Confirmar eliminación")) {
        return;
    }

    boton.disabled = true;
    boton.textContent = "Eliminando...";

    try {

        await apiFetch(
            `/admin/eventos/${eventoAdminActualId}`,
            {
                method: "DELETE",
                auth: true
            }
        );

        cerrarDetalleEventoAdmin();

        await cargarEventosAdmin();
        await cargarEventos();

    } catch (error) {

        mostrarErrorAccionEvento(
            error,
            "No fue posible eliminar el borrador."
        );

        boton.disabled = false;
        boton.textContent = "Eliminar borrador";
    }
}

function mostrarErrorAccionEvento(error, mensajeFallback) {
    if (!detalleAdminEvento) return;

    detalleAdminEvento
        .querySelectorAll(".admin-action-error")
        .forEach((elemento) => elemento.remove());

    const titulo = obtenerTituloError(mensajeFallback);

    const errores = obtenerListaErrores(error?.data);

    const contenedor = document.createElement("div");

    contenedor.className =
        "admin-message admin-message-error admin-action-error";

    const tituloElemento = document.createElement("h4");

    tituloElemento.textContent = titulo;

    contenedor.appendChild(tituloElemento);

    agregarDetalleErrores(
        contenedor,
        errores,
        "admin-error-list"
    );

    const acciones =
        detalleAdminEvento.querySelector(".admin-detail-actions");

    if (acciones) {
        acciones.insertAdjacentElement(
            "afterend",
            contenedor
        );
    } else {
        detalleAdminEvento.prepend(contenedor);
    }
}

function mostrarFormularioAgregarTipo() {
    const formulario = document.getElementById("formAgregarTipoBoleto");

    if (!formulario) return;

    formulario.classList.remove("hidden");

    formulario.scrollIntoView({
        behavior: "smooth",
        block: "start"
    });
}

function ocultarFormularioAgregarTipo() {
    const formulario = document.getElementById("formAgregarTipoBoleto");

    if (!formulario) return;

    formulario.classList.add("hidden");

    limpiarFormularioAgregarTipo();
}

function limpiarFormularioAgregarTipo() {
    const form = document.getElementById("agregarTipoBoletoForm");
    const mensaje = document.getElementById("mensajeAgregarTipoBoleto");

    form?.reset();

    if (mensaje) {
        mensaje.innerHTML = "";
        mensaje.classList.add("hidden");
    }
}

async function manejarAgregarTipoBoleto(event) {
    event.preventDefault();

    // Sin validación nativa del navegador (el form ya tiene `novalidate`):
    // el backend es la única fuente de verdad y sus errores se muestran abajo.
    if (!eventoAdminActualId) {
        return;
    }

    const datos = {
        nombre: document
            .getElementById("tipoBoletoNombre")
            .value
            .trim(),

        precio: Number(
            document.getElementById("tipoBoletoPrecio").value
        ),

        cantidadTotal: Number(
            document.getElementById("tipoBoletoCantidad").value
        )
    };

    setBotonAgregarTipoLoading(true);

    limpiarMensajeAgregarTipo();

    try {

        await apiFetch(
            `/admin/eventos/${eventoAdminActualId}/agregar-tipo-boleto`,
            {
                method: "POST",
                auth: true,
                body: datos
            }
        );

        await cargarDetalleEventoAdmin(eventoAdminActualId);

    } catch (error) {

        mostrarErrorAgregarTipo(error);

    } finally {

        setBotonAgregarTipoLoading(false);
    }
}

function limpiarMensajeAgregarTipo() {
    const mensaje = document.getElementById("mensajeAgregarTipoBoleto");

    if (!mensaje) return;

    mensaje.innerHTML = "";
    mensaje.classList.add("hidden");
}

function setBotonAgregarTipoLoading(loading) {
    const boton = document.getElementById("btnGuardarTipoBoleto");

    if (!boton) return;

    boton.disabled = loading;

    boton.textContent = loading
        ? "Agregando..."
        : "Agregar tipo";
}

function mostrarErrorAgregarTipo(error) {
    const mensaje = document.getElementById("mensajeAgregarTipoBoleto");

    if (!mensaje) return;

    const titulo = obtenerTituloError("No fue posible agregar el tipo de boleto.");

    const errores = obtenerListaErrores(error?.data);

    mensaje.innerHTML = "";

    const tituloElemento = document.createElement("strong");
    tituloElemento.textContent = titulo;

    mensaje.appendChild(tituloElemento);

    agregarDetalleErrores(
        mensaje,
        errores,
        "admin-error-list"
    );

    mensaje.classList.remove(
        "hidden",
        "admin-form-message-success"
    );

    mensaje.classList.add(
        "admin-form-message-error"
    );
}

function crearTiposBoletoHtml(tiposBoleto) {
    return `
        <div class="admin-ticket-grid">
            ${tiposBoleto
                .map((tipo) => `
                    <article class="admin-ticket-card">

                        <div class="admin-ticket-card-header">
                            <h5>
                                ${escaparHtml(tipo.nombre)}
                            </h5>

                            <span>
                                $${formatearPrecio(tipo.precio)}
                            </span>
                        </div>

                        <div class="admin-ticket-data">
                            <p>
                                <strong>Total:</strong>
                                ${tipo.cantidadTotal}
                            </p>

                            <p>
                                <strong>Disponibles:</strong>
                                ${tipo.disponibles}
                            </p>
                        </div>

                    </article>
                `)
                .join("")}
        </div>
    `;
}

function formatearPrecio(precio) {
    const numero = Number(precio);

    if (Number.isNaN(numero)) {
        return "0.00";
    }

    return numero.toLocaleString("es-MX", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function cerrarDetalleEventoAdmin() {
    detalleAdminEvento?.classList.add("hidden");
    detalleAdminEvento.innerHTML = "";
}

function mostrarErrorDetalleEvento(error) {
    if (!detalleAdminEvento) return;

    const titulo = obtenerTituloError("No fue posible cargar el evento.");

    const errores = obtenerListaErrores(error?.data);

    detalleAdminEvento.innerHTML = `
        <div class="admin-message admin-message-error">
            <h4>${escaparHtml(titulo)}</h4>
            <div id="erroresDetalleAdmin"></div>
        </div>
    `;

    const contenedorErrores =
        document.getElementById("erroresDetalleAdmin");

    agregarDetalleErrores(
        contenedorErrores,
        errores,
        "admin-error-list"
    );
}

function crearTarjetaEvento(evento) {
    const fechaInicio = formatearFecha(evento.fechaInicio);

    return `
        <article class="admin-event-card">
            <span class="admin-event-status status-${escaparHtml(String(evento.estado || "").toLowerCase())}">
                ${escaparHtml(evento.estado)}
            </span>

            <h4>${escaparHtml(evento.nombre)}</h4>

            <p>
                <strong>Ubicación:</strong>
                ${escaparHtml(evento.ubicacion)}
            </p>

            <p>
                <strong>Inicio:</strong>
                ${escaparHtml(fechaInicio)}
            </p>

            <div class="admin-event-actions">
                <button
                    type="button"
                    class="btn btn-outline"
                    data-admin-evento-id="${evento.id}"
                >
                    Gestionar
                </button>
            </div>
        </article>
    `;
}

function formatearFecha(fecha) {
    if (!fecha) return "Sin fecha";

    const fechaObjeto = new Date(fecha);

    if (Number.isNaN(fechaObjeto.getTime())) {
        return fecha;
    }

    return fechaObjeto.toLocaleString("es-MX", {
        dateStyle: "medium",
        timeStyle: "short"
    });
}

function mostrarErrorEventos(error) {
    if (!listaAdminEventos) return;

    const titulo = obtenerTituloError("No fue posible cargar los eventos.");

    const errores = obtenerListaErrores(error?.data);

    listaAdminEventos.innerHTML = `
        <div class="admin-message admin-message-error">
            <h4>${escaparHtml(titulo)}</h4>
            <div id="erroresCargaAdmin"></div>
        </div>
    `;

    const contenedorErrores =
        document.getElementById("erroresCargaAdmin");

    agregarDetalleErrores(
        contenedorErrores,
        errores,
        "admin-error-list"
    );
}

/* =========================
   DASHBOARD ADMIN
========================= */

const ETIQUETAS_ESTADO_EVENTO = {
    BORRADOR: "Borrador",
    PUBLICADO: "Publicado",
    INICIADO: "Iniciado",
    FINALIZADO: "Finalizado",
    CANCELADO: "Cancelado"
};

const ORDEN_ESTADOS_EVENTO = [
    "BORRADOR",
    "PUBLICADO",
    "INICIADO",
    "FINALIZADO",
    "CANCELADO"
];

async function mostrarDashboardAdmin() {
    if (!puedeAdministrar || !dashboardAdmin) return;

    dashboardAdmin.classList.remove("hidden");

    listaAdminEventos?.classList.add("hidden");
    detalleAdminEvento?.classList.add("hidden");
    formCrearEventoContainer?.classList.add("hidden");

    if (dashboardAdminContenido) {
        dashboardAdminContenido.innerHTML = `
            <div class="admin-message">
                <p>Cargando dashboard...</p>
            </div>
        `;
    }

    dashboardAdmin.scrollIntoView({
        behavior: "smooth",
        block: "start"
    });

    try {
        const data = await apiFetch("/admin/eventos/dashboard", {
            auth: true
        });

        renderizarDashboardAdmin(data);

    } catch (error) {
        mostrarErrorDashboard(error);
    }
}

function cerrarDashboardAdmin() {
    dashboardAdmin?.classList.add("hidden");
    listaAdminEventos?.classList.remove("hidden");

    if (dashboardAdminContenido) {
        dashboardAdminContenido.innerHTML = "";
    }
}

function renderizarDashboardAdmin(data) {
    if (!dashboardAdminContenido) return;

    if (!data) {
        dashboardAdminContenido.innerHTML = `
            <div class="admin-message">
                <h4>Sin datos</h4>
                <p>No hay informacion disponible del dashboard.</p>
            </div>
        `;

        return;
    }

    const estados = data.totalEventosPorEstado || {};
    const eventos = Array.isArray(data.boletosVendidosPorEvento)
        ? data.boletosVendidosPorEvento
        : [];

    dashboardAdminContenido.innerHTML = `
        <div class="dashboard-kpi-grid">
            ${crearKpiDashboard("Boletos vendidos", data.totalBoletosVendidos, "kpi-naranja")}
            ${crearKpiDashboard("Ingresos", formatearMonedaDashboard(data.totalIngresos), "kpi-verde")}
            ${crearKpiDashboard("Eventos", data.totalEventos, "kpi-azul")}
            ${crearKpiDashboard("Tipos de boleto", data.totalTiposBoleto, "kpi-morado")}
            ${crearKpiDashboard("Boletos reservados", data.totalBoletosReservados, "kpi-amarillo")}
            ${crearKpiDashboard("Boletos usados", data.totalBoletosUsados, "kpi-rojo")}
            ${crearKpiDashboard("Usuarios registrados", data.totalUsuariosRegistrados, "kpi-azul")}
            ${crearKpiDashboard("Usuarios activos", data.totalUsuariosActivos, "kpi-verde")}
            ${crearKpiDashboard("Usuarios inactivos", data.totalUsuariosInactivos, "kpi-rojo")}
        </div>

        <div class="dashboard-section">
            <div class="dashboard-section-header">
                <div>
                    <span class="eyebrow">EVENTOS</span>
                    <h4>Eventos por estado</h4>
                </div>
            </div>

            <div class="dashboard-state-grid">
                ${crearEstadosEventosHtml(estados, Number(data.totalEventos) || 0)}
            </div>
        </div>

        <div class="dashboard-section">
            <div class="dashboard-section-header">
                <div>
                    <span class="eyebrow">VENTAS</span>
                    <h4>Boletos vendidos por evento</h4>
                </div>
            </div>

            ${
                eventos.length > 0
                    ? `
                        <div class="dashboard-events-grid">
                            ${eventos.map(crearEventoDashboardHtml).join("")}
                        </div>
                    `
                    : `
                        <div class="admin-message">
                            <h4>Sin ventas registradas</h4>
                            <p>Aun no hay eventos con boletos vendidos.</p>
                        </div>
                    `
            }
        </div>
    `;
}

function crearKpiDashboard(etiqueta, valor, clase) {
    return `
        <article class="dashboard-kpi ${clase}">
            <span>${escaparHtml(etiqueta)}</span>
            <strong>${escaparHtml(formatearNumeroDashboard(valor))}</strong>
        </article>
    `;
}

function crearEstadosEventosHtml(estados, totalEventos) {
    return ORDEN_ESTADOS_EVENTO
        .map((estado) => {
            const total = Number(estados[estado] ?? 0);

            const porcentaje = totalEventos > 0
                ? Math.round((total / totalEventos) * 100)
                : 0;

            return `
                <article class="dashboard-state-card status-${estado.toLowerCase()}">
                    <div class="dashboard-state-info">
                        <span>${escaparHtml(ETIQUETAS_ESTADO_EVENTO[estado] || estado)}</span>
                        <strong>${escaparHtml(formatearNumeroDashboard(total))}</strong>
                    </div>

                    <div class="dashboard-state-bar">
                        <span style="width: ${porcentaje}%"></span>
                    </div>

                    <small>${porcentaje}% del total</small>
                </article>
            `;
        })
        .join("");
}

function crearEventoDashboardHtml(evento) {
    const tiposBoleto = Array.isArray(evento.tiposBoleto)
        ? evento.tiposBoleto
        : [];

    return `
        <article class="dashboard-event-card">
            <div class="dashboard-event-header">
                <div>
                    <h5>${escaparHtml(evento.nombreEvento)}</h5>
                    <p>
                        ${escaparHtml(formatearNumeroDashboard(evento.totalBoletosVendidos))}
                        boletos vendidos
                    </p>
                </div>

                <strong class="dashboard-event-income">
                    ${escaparHtml(formatearMonedaDashboard(evento.totalIngresos))}
                </strong>
            </div>

            <div class="dashboard-event-meta">
                ${escaparHtml(formatearNumeroDashboard(evento.totalTiposBoleto))}
                tipos de boleto
            </div>

            ${
                tiposBoleto.length > 0
                    ? `
                        <ul class="dashboard-ticket-list">
                            ${tiposBoleto.map(crearTipoBoletoDashboardHtml).join("")}
                        </ul>
                    `
                    : `
                        <p class="dashboard-empty">
                            Sin tipos de boleto vendidos.
                        </p>
                    `
            }
        </article>
    `;
}

function crearTipoBoletoDashboardHtml(tipoBoleto) {
    return `
        <li>
            <span>${escaparHtml(tipoBoleto.nombre)}</span>
            <strong>${escaparHtml(formatearNumeroDashboard(tipoBoleto.cantidadVendida))}</strong>
        </li>
    `;
}

function formatearNumeroDashboard(valor) {
    const numero = Number(valor);

    if (!Number.isFinite(numero)) {
        return String(valor ?? "0");
    }

    return numero.toLocaleString("es-MX");
}

function formatearMonedaDashboard(valor) {
    return `$${formatearPrecio(valor)}`;
}

function mostrarErrorDashboard(error) {
    if (!dashboardAdminContenido) return;

    const titulo = obtenerTituloError("No fue posible cargar el dashboard.");

    const errores = obtenerListaErrores(error?.data);

    dashboardAdminContenido.innerHTML = `
        <div class="admin-message admin-message-error">
            <h4>${escaparHtml(titulo)}</h4>
            <div id="erroresDashboardAdmin"></div>
        </div>
    `;

    agregarDetalleErrores(
        document.getElementById("erroresDashboardAdmin"),
        errores,
        "admin-error-list"
    );
}