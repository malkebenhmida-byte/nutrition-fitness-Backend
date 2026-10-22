package tn.rnu.isetr.nutritionfitness

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ResetPasswordActivity : AppCompatActivity() {
    private lateinit var token: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reset_password)
        token = findViewById(R.id.tokenInput); password = findViewById(R.id.passwordInput)
        status = findViewById(R.id.statusText)
        findViewById<TextView>(R.id.emailInfo).text = "Enter the reset token sent to ${intent.getStringExtra("email").orEmpty()}"
        findViewById<Button>(R.id.resetButton).setOnClickListener { reset() }
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }
    }
    private fun reset() {
        if (token.value().isBlank() || password.text.isNullOrBlank()) { status.text = "Enter the token and new password."; return }
        lifecycleScope.launch {
            try {
                val tokenValue = token.value()
                val check = RetrofitClient.api.checkResetToken(tokenValue)
                if (!check.isSuccessful) { status.text = errorMessage(check.code(), check.errorBody()?.string()); return@launch }
                val response = RetrofitClient.api.resetPassword(ResetPasswordRequest(tokenValue, password.text.toString()))
                if (response.isSuccessful) {
                    status.text = "Password reset. Please sign in."
                    startActivity(Intent(this@ResetPasswordActivity, MainActivity::class.java)); finish()
                } else status.text = errorMessage(response.code(), response.errorBody()?.string())
            } catch (e: Exception) { status.text = "Connection error: ${e.message ?: "Could not reach server"}." }
        }
    }
}
