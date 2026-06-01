package com.example.google_translator

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class welcome : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        val getStartedButton = findViewById<Button>(R.id.getStartedButton)

        getStartedButton.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java) // Redirect From Welcome To Main Page.
            startActivity(intent)
            // Applying animation (Slide-Up).
            overridePendingTransition(R.anim.slide_up, R.anim.no_animation)
        }
    }
}
