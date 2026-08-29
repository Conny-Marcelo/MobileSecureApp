package uag.computo.movil.mobilesecureapp.data.model

/**
 * Modelo de respuesta recibido desde la API REST.
 *
 * Representa la información devuelta por el endpoint GET
 * y también la respuesta generada después de un POST.
 */
data class ApiPost(

    val userId: Int = 0,

    val id: Int = 0,

    val title: String = "",

    val body: String = ""
)
