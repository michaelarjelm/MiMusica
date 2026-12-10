// Paquete principal de la aplicación
package com.example.mimusica

// Importación de Bundle para recibir el estado de la actividad
import android.os.Bundle
// Importación de View para manejar eventos de clic desde el layout XML
import android.view.View
// Importación de EditText para leer el estado de ánimo ingresado por el usuario
import android.widget.EditText
// Importación de TextView para mostrar la respuesta generada
import android.widget.TextView
// Importación para habilitar diseño de borde a borde (edge-to-edge)
import androidx.activity.enableEdgeToEdge
// Importación de AppCompatActivity, clase base de la pantalla
import androidx.appcompat.app.AppCompatActivity
// Importación de ViewCompat para aplicar márgenes seguros de barras del sistema
import androidx.core.view.ViewCompat
// Importación de WindowInsetsCompat para obtener el tamaño de las barras del sistema
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

// Actividad que genera recomendaciones musicales según el estado de ánimo
class IAActivity : AppCompatActivity() {
    // Método que se ejecuta al crear la pantalla
    override fun onCreate(savedInstanceState: Bundle?) {
        // Llama a la implementación de la clase padre
        super.onCreate(savedInstanceState)
        // Habilita el modo pantalla completa detrás de las barras del sistema
        enableEdgeToEdge()
        // Asigna el diseño XML activity_ia a esta actividad
        setContentView(R.layout.activity_ia)
        // Configura un listener para ajustar el padding según las barras del sistema
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            // Obtiene las dimensiones de las barras del sistema
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Aplica el padding correspondiente a la vista principal
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            // Devuelve los insets procesados
            insets
        }
    }

    // Se ejecuta al pulsar el botón Volver
    fun btnVolverOnClick(view: View) {
        // Cierra la actividad actual y regresa a la anterior
        finish()
    }

    // Se ejecuta al pulsar el botón Generar playlist
    fun btnGenerarOnClick(view: View) {
        // Obtiene la referencia al campo donde el usuario escribe su estado de ánimo
        val edtAnimo = findViewById<EditText>(R.id.edtAnimoIA)
        // Obtiene la referencia al TextView donde se mostrará la respuesta
        val txtRespuesta = findViewById<TextView>(R.id.txtRespuestaIA)
        // Lee el texto ingresado y elimina espacios al inicio y al final
        val animo = edtAnimo.text.toString().trim()

        // Verifica si el campo está vacío
        if (animo.isEmpty()) {
            // Muestra un mensaje de error en el campo de texto
            edtAnimo.error = "Coméntanos como te sientes"
            // Coloca el foco en el campo para que el usuario escriba
            edtAnimo.requestFocus()
            // Detiene la ejecución del método
            return
        }

        // Muestra un mensaje temporal indicando el estado de ánimo buscado
        txtRespuesta.text = getString(R.string.ia_leyendo)
        leerCanciones(animo)
    }

    fun leerCanciones(animo: String)
    {
        val txtRespuesta = findViewById<TextView>(R.id.txtRespuestaIA)
        val uid = FirebaseAuth.getInstance().currentUser!!.uid
        val db = FirebaseFirestore.getInstance()

        db.collection("usuarios").document(uid).collection("canciones")
            .get()
            .addOnCompleteListener (this){ entregado->
                if(entregado.isSuccessful)
                {
                    var lista=""
                    for (documento in entregado.result)
                    {
                        val titulo = documento.getString("titulo")?:""
                        val artista = documento.getString("artista")?:""
                        val genero = documento.getString("genero")?:""
                        lista = lista + "- " + titulo + ", " + artista + " (" + genero + ")\n"
                    }
                    if(lista.isEmpty())
                    {
                        txtRespuesta.text=getString(R.string.ia_sin_canciones)
                    }else
                    {
                        pedirPlaylist(animo, lista)
                    }
                }else
                {
                    txtRespuesta.text = getString(R.string.ia_error, entregado.exception?.message)

                }

            }
    }

    fun pedirPlaylist(animo: String, lista: String)
    {
        val txtRespuesta =findViewById<TextView>(R.id.txtRespuestaIA)
        txtRespuesta.text= getString(R.string.ia_pensando)
        val modelo = Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(getString(R.string.ia_modelo))
        val instruccion = getString(R.string.ia_instruccion, animo, lista)
        lifecycleScope.launch{
            try {
                val respuesta = modelo.generateContent(instruccion)
                txtRespuesta.text= respuesta.text

            }catch (e: Exception){
                txtRespuesta.text=getString(R.string.ia_error,e.message)
            }
        }
    }
}
