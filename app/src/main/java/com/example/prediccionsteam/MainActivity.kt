package com.example.prediccionsteam

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

// --- 1. MODELOS DE DATOS ---
// Estructuras de datos para mapear el JSON de envío y recepción
data class PredictionRequest(
    val price: Double,
    val age_restriction: Int,
    val rating: Double,
    val difficulty: Int,
    val length: Int,
    val release_year: Int,
    val release_month: Int
)

data class PredictionResponse(
    val status: String,
    val descargas_estimadas: Int
)

// --- 2. INTERFAZ DE RETROFIT ---
// Aquí agregamos el @Header para saltarnos la pantalla de advertencia de Localtunnel
interface SteamApiService {
    @POST("predecir")
    fun obtenerPrediccion(
        @Header("Bypass-Tunnel-Reminder") bypass: String,
        @Body request: PredictionRequest
    ): Call<PredictionResponse>
}

// --- 3. ACTIVIDAD PRINCIPAL ---
class MainActivity : AppCompatActivity() {

    // Tu URL activa de Colab (recuerda que si reinicias Colab esta URL cambia)
    private val BASE_URL = "https://clean-dryers-type.loca.lt"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Conectamos los componentes visuales del XML con el código Kotlin
        val etPrecio = findViewById<EditText>(R.id.etPrecio)
        val etRating = findViewById<EditText>(R.id.etRating)
        val etYear = findViewById<EditText>(R.id.etYear)
        val btnCalcular = findViewById<Button>(R.id.btnCalcular)
        val tvResultado = findViewById<TextView>(R.id.tvResultado)

        // Inicializamos el cliente de Retrofit
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val apiService = retrofit.create(SteamApiService::class.java)

        // Configuramos la acción que se ejecuta al presionar el botón
        btnCalcular.setOnClickListener {
            tvResultado.text = "Calculando con el modelo .PKL..."

            // Capturamos los datos numéricos de las cajas de texto (cero por defecto si están vacías)
            val precio = etPrecio.text.toString().toDoubleOrNull() ?: 0.0
            val rating = etRating.text.toString().toDoubleOrNull() ?: 0.0
            val año = etYear.text.toString().toIntOrNull() ?: 2026

            // Construimos el objeto JSON que espera el script de Python
            val datosJuego = PredictionRequest(
                price = precio,
                age_restriction = 0,
                rating = rating,
                difficulty = 3,
                length = 20,
                release_year = año,
                release_month = 6
            )

            // Enviamos los datos asíncronamente pasando "true" en el Header del bypass
            apiService.obtenerPrediccion("true", datosJuego).enqueue(object : Callback<PredictionResponse> {
                override fun onResponse(call: Call<PredictionResponse>, response: Response<PredictionResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val descargas = response.body()!!.descargas_estimadas
                        // ¡ÉXITO! Pintamos el resultado final en la pantalla del teléfono
                        tvResultado.text = "¡Éxito! Estimación:\n$descargas descargas"
                    } else {
                        tvResultado.text = "Error en el servidor Python: ${response.code()}"
                    }
                }

                override fun onFailure(call: Call<PredictionResponse>, t: Throwable) {
                    // Si hay un error de conexión, lo mostramos aquí
                    tvResultado.text = "Error de red: ${t.message}"
                }
            })
        }
    }
}