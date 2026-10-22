package tn.rnu.isetr.nutritionfitness

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ForgotPasswordActivity : AppCompatActivity() {
    private lateinit var email: EditText
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)
        email = findViewById(R.id.emailInput); status = findViewById(R.id.statusText)
        findViewById<Button>(R.id.sendButton).setOnClickListener {
            if (email.value().isBlank()) { status.text = "Enter your email address."; return@setOnClickListener }
            val address = email.value()
            lifecycleScope.launch {
                try {
                    val response = RetrofitClient.api.forgotPassword(ForgotPasswordRequest(address))
                    if (response.isSuccessful) {
                        val intent = Intent(this@ForgotPasswordActivity, ResetPasswordActivity::class.java)
                        intent.putExtra("email", address); startActivity(intent)
                    } else status.text = errorMessage(response.code(), response.errorBody()?.string())
                } catch (e: Exception) { status.text = "Connection error: ${e.message ?: "Could not reach server"}." }
            }
        }
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }
    }
}
