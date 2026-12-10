package com.learntospell.myapplication;

import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class CreditActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_credit);

        Button btnKembali = findViewById(R.id.btnKembaliCredit);
        btnKembali.setOnClickListener(v -> finish());
    }
}