package uag.computo.movil.mobilesecureapp.data.model

/**
 * Modelo utilizado para enviar información mediante POST.
 *
 * Se mantiene separado del modelo de respuesta porque
 * el servidor genera el identificador del recurso.
 */
data class ApiPostRequest(

    val title: String,

    val body: String,

    val userId: Int
)
