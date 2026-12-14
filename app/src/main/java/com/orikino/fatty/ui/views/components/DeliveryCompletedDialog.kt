package com.orikino.fatty.ui.views.components

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import com.orikino.fatty.R
import com.orikino.fatty.databinding.LayoutConfirmCancelDialogBinding

/**
 * "Delivery Completed!" dialog with Later / Rate Now, shown on the order and parcel detail screens
 * once the order is delivered. It can only be closed with a button. Reuses the confirm dialog layout.
 */
object DeliveryCompletedDialog {

    fun show(
        context: Context,
        isParcel: Boolean,
        onLater: () -> Unit,
        onRateNow: () -> Unit
    ): AlertDialog {
        val binding = LayoutConfirmCancelDialogBinding.inflate(LayoutInflater.from(context))
        return AlertDialog.Builder(context).setView(binding.root).create().apply {
            window?.setBackgroundDrawableResource(android.R.color.transparent)
            setCancelable(false)
            binding.tvTitle.setText(R.string.txt_delivery_completed)
            binding.tvDesc.setText(
                if (isParcel) R.string.txt_parcel_delivered_desc else R.string.txt_order_delivered_desc
            )
            binding.ivClose.visibility = View.GONE
            binding.btnCancel.setText(R.string.txt_later)
            binding.btnContact.setText(R.string.txt_rate_now)
            binding.btnCancel.setOnClickListener {
                dismiss()
                onLater()
            }
            binding.btnContact.setOnClickListener {
                dismiss()
                onRateNow()
            }
            show()
        }
    }
}
