package com.example.smartpomodorofocustimer

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class FinishActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_finish)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.finish_main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val tvFinishTitle = findViewById<TextView>(R.id.tvFinishTitle)
        val tvFinishTime = findViewById<TextView>(R.id.tvFinishTime)
        val btnBack = findViewById<Button>(R.id.btnBack)

        tvFinishTitle.text = getString(R.string.finish_title)
        tvFinishTime.text = getString(R.string.finish_time)

        btnBack.setOnClickListener {
            finish()
        }
    }
}
