package com.example.ai

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * 100% offline accounting assistant service.
 * Executes all analytics, Persian natural-language transaction parsing,
 * financial calculators, and QR/barcode invoice scanning locally on device
 * without any internet connection or cloud API calls.
 */
class FinancialAiService {

  fun analyzeOffline(
    prompt: String,
    snapshot: OfflineFinancialSnapshot,
  ): OfflineAnalysisReport = OfflineAccountingEngine.answer(prompt, snapshot)

  fun computeHealthScore(snapshot: OfflineFinancialSnapshot): Int =
    OfflineAccountingEngine.computeHealthScore(snapshot)

  fun parseTransactionFromText(
    text: String,
    currency: String,
  ): ParsedTransactionDraft {
    return OfflineTransactionParser.parseTransaction(text, currency)
      ?: throw IllegalArgumentException(
        "مبلغ معتبری در متن پیدا نشد. مثال: «۳۵۰ هزار خرید سوپرمارکت» یا «۲ میلیون و ۵۰۰ حقوق»",
      )
  }

  fun evaluateCalculator(
    text: String,
    currency: String,
  ): OfflineAnalysisReport? = OfflineTransactionParser.tryEvaluateCalculator(text, currency)

  /**
   * Scans barcodes/QR codes on a selected invoice image completely offline using bundled ML Kit.
   */
  suspend fun scanInvoiceBarcodeOffline(bitmap: Bitmap): String? =
    suspendCancellableCoroutine { cont ->
      val image = InputImage.fromBitmap(bitmap, 0)
      val scanner = BarcodeScanning.getClient()
      scanner.process(image)
        .addOnSuccessListener { barcodes ->
          val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.trim()
          scanner.close()
          if (cont.isActive) cont.resume(value)
        }
        .addOnFailureListener {
          scanner.close()
          if (cont.isActive) cont.resume(null)
        }
      cont.invokeOnCancellation { scanner.close() }
    }
}
