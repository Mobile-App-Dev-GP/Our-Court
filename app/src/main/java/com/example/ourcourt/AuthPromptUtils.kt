package com.example.ourcourt

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

object AuthPromptUtils {

    fun showSignInPrompt(
        context: Context,
        actionDescription: String,
        onSignInRequested: (() -> Unit)? = null
    ) {
        val dialog = BottomSheetDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_sign_in_prompt, null)
        dialog.setContentView(view)

        val tvTitle = view.findViewById<TextView>(R.id.tv_prompt_title)
        val tvMessage = view.findViewById<TextView>(R.id.tv_prompt_message)
        val btnSignIn = view.findViewById<MaterialButton>(R.id.btn_prompt_sign_in)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btn_prompt_cancel)

        tvTitle.text = "Sign In Required"
        tvMessage.text = "Please sign in or create an account to $actionDescription."

        btnSignIn.setOnClickListener {
            dialog.dismiss()
            if (onSignInRequested != null) {
                onSignInRequested()
            } else {
                val intent = Intent(context, SignInActivity::class.java)
                context.startActivity(intent)
            }
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
