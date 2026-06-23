package com.example.exepensenoter.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.exepensenoter.data.LoansCSVManager
import java.util.Calendar

class EMIWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val loansManager = LoansCSVManager(applicationContext)
        val loans = loansManager.readLoans()
        
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        
        loans.filter { it.dueDate == today }.forEach { loan ->
            showNotification(loan.bankName, loan.emiAmount, loan.loanType.getDisplayName())
        }
        
        return Result.success()
    }

    private fun showNotification(bankName: String, amount: Double, loanType: String) {
        val channelId = "emi_reminder"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Loan Reminder", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("Loan Payment Reminder")
            .setContentText("$loanType EMI Due\nBank: $bankName\nAmount: ₹${"%.2f".format(amount)}")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$loanType EMI Due\nBank: $bankName\nAmount: ₹${"%.2f".format(amount)}"))
            .setAutoCancel(true)
            .build()

        notificationManager.notify(bankName.hashCode(), notification)
    }
}
