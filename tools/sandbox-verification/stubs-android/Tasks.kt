@file:Suppress("unused", "UNUSED_PARAMETER")
package com.google.android.gms.tasks
abstract class CancellationToken
class CancellationTokenSource { val token: CancellationToken get() = throw UnsupportedOperationException(); fun cancel() {} }
fun interface OnSuccessListener<T> { fun onSuccess(r: T) }
fun interface OnFailureListener { fun onFailure(e: Exception) }
fun interface OnCanceledListener { fun onCanceled() }
abstract class Task<T> {
    abstract fun addOnSuccessListener(l: OnSuccessListener<in T>): Task<T>
    abstract fun addOnFailureListener(l: OnFailureListener): Task<T>
    abstract fun addOnCanceledListener(l: OnCanceledListener): Task<T>
}
