package pl.buda.ios

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlin.time.Clock

@Serializable internal class SavedLogin(val email:String,val password:String,val identities:Set<String>,val nextAttempt:Long=0,val blocked:Boolean=false) {
 override fun toString()="SavedLogin(redacted)"
}
// Separate vault: never part of StoredSession, offline data or push exports.
class LoginMemory(private val vault:SessionVault,private val now:()->Long={Clock.System.now().toEpochMilliseconds()}) {
 private val mutex=Mutex()
 private var revision=0
 private fun read():SavedLogin?=try { vault.read()?.let { sessionJson.decodeFromString(SavedLogin.serializer(),it) } } catch(_:Exception) { null }
 fun has(identity:String)=read()?.identities?.contains(identity)==true
 fun email(identity:String?=null):String=read()?.takeIf { identity==null || identity in it.identities }?.email.orEmpty()
 fun save(email:String,password:String,identities:Set<String>):Boolean {
  if(email.isBlank()||password.isBlank()||identities.isEmpty())return false
  revision++
  val prior=read()
  val known=if(prior?.email==email.trim() && prior.password==password) prior.identities+identities else identities
  return vault.write(sessionJson.encodeToString(SavedLogin.serializer(),SavedLogin(email.trim(),password,known)))
 }
 fun clear():Boolean { revision++;return vault.clear() }
 // An explicit user tap can retry a blocked/throttled login. The secret never enters UI state.
 suspend fun <T> useSaved(identity:String,email:String,action:suspend(String,String)->T):T=mutex.withLock {
  val saved=read() ?: throw SavedLoginUnavailableException()
  if(identity !in saved.identities || saved.email!=email.trim())throw SavedLoginUnavailableException()
  val attempt=revision
  if(!vault.write(sessionJson.encodeToString(SavedLogin.serializer(),SavedLogin(saved.email,saved.password,saved.identities,now()+600000))))throw SavedLoginUnavailableException()
  try { action(saved.email,saved.password) }
  catch(e:CancellationException){throw e}
  catch(e:Exception){
   if(invalidatesSavedLogin(e) && attempt==revision) vault.write(sessionJson.encodeToString(SavedLogin.serializer(),SavedLogin(saved.email,saved.password,saved.identities,now()+600000,true)))
   throw e
  }
 }
 suspend fun <T> automatic(identity:String,action:suspend(String,String)->T):T?=mutex.withLock {
  val attempt=revision
  val saved=read() ?: return@withLock null
  if(identity !in saved.identities || saved.blocked || now()<saved.nextAttempt)return@withLock null
  // Persist the throttle before touching the network, including across relaunches.
  if(!vault.write(sessionJson.encodeToString(SavedLogin.serializer(),SavedLogin(saved.email,saved.password,saved.identities,now()+600000))))return@withLock null
  try { action(saved.email,saved.password) }
  catch(e:CancellationException){throw e}
  catch(e:Exception){
   val terminal=invalidatesSavedLogin(e)
   if(terminal && attempt==revision) vault.write(sessionJson.encodeToString(SavedLogin.serializer(),SavedLogin(saved.email,saved.password,saved.identities,now()+600000,true)))
   throw e
  }
 }
}
internal fun loginIdentity(s:Student)=scopeKey(listOf(s.tenant.orEmpty(),s.account.unit.restUrl.trimEnd('/').removeSuffix("/api"),s.account.unit.id.toString(),s.account.pupil.id.toString(),s.account.caretakerId.toString(),s.account.profileId.orEmpty(),s.account.pupil.loginId.toString()))
internal fun needsDiaryLogin(e:Exception)=e is io.github.szpontium.api.hebe.ExpiredTokenException ||
 e is io.github.szpontium.api.hebe.CertificateNotFoundException ||
 (e is io.github.szpontium.api.hebe.HttpUnsuccessfulStatusException && e.message?.startsWith("401:")==true)

internal class SavedLoginUnavailableException:Exception("SavedLoginUnavailable")
private fun invalidatesSavedLogin(e:Exception)=
 e is io.github.szpontium.api.prometheus.PrometheusConsentException ||
 e is io.github.szpontium.api.prometheus.PrometheusEmailNotConfirmedException ||
 e.message=="Invalid credentials" || e.message=="AccountMailboxMismatch" || e.message=="AccountIdentityMismatch" ||
 e.message?.startsWith("Captcha validation failed")==true
