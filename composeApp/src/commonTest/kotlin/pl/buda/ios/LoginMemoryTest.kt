package pl.buda.ios
import kotlin.test.*
import kotlinx.coroutines.test.runTest
import io.github.szpontium.api.prometheus.MessagesAccessException

class LoginMemoryTest {
 @Test fun secretIsSeparateAndScopedToProvedAccounts()=runTest {
  val vault=MemoryVault();val memory=LoginMemory(vault)
  assertFalse(memory.has("child"))
  assertTrue(memory.save(" parent@example.invalid ","secret",setOf("child")))
  assertEquals("parent@example.invalid",memory.email("child"))
  var calls=0
  assertNull(memory.automatic("another") { _,_ -> calls++;true })
  assertEquals(0,calls)
  assertEquals("ok",memory.automatic("child") { email,password ->
   assertEquals("parent@example.invalid",email);assertEquals("secret",password);"ok"
  })
  assertFalse(SavedLogin("email","secret",setOf("child")).toString().contains("secret"))
  assertTrue(memory.clear());assertNull(vault.read())
 }
 @Test fun retryThrottleSurvivesRelaunchAndPreventsRepeatedLogin()=runTest {
  val vault=MemoryVault();var now=1000L;val first=LoginMemory(vault){now}
  first.save("email","pass",setOf("one"))
  var calls=0
  assertEquals(true,first.automatic("one"){_,_->calls++;true})
  val restored=LoginMemory(vault){now}
  assertNull(restored.automatic("one"){_,_->calls++;true})
  now+=600001
  assertEquals(true,restored.automatic("one"){_,_->calls++;true})
  assertEquals(2,calls)
 }
 @Test fun rejectedPasswordStopsAutomaticLoginUntilUserUpdatesIt()=runTest {
  val vault=MemoryVault();var now=0L;val memory=LoginMemory(vault){now}
  memory.save("email","wrong",setOf("one"))
  assertFailsWith<IllegalStateException>{memory.automatic("one"){_,_->error("Invalid credentials")}}
  now+=86400000
  assertNull(LoginMemory(vault){now}.automatic("one"){_,_->fail("must not retry wrong password")})
  memory.save("email","correct",setOf("one"))
  assertEquals(true,memory.automatic("one"){_,p->p=="correct"})
 }
 @Test fun unavailableVaultNeverStartsLogin()=runTest {
  val vault=object:SessionVault{
   override fun read():String?="KEYCHAIN_UNAVAILABLE"
   override fun write(value:String)=false
   override fun clear()=false
  }
  val memory=LoginMemory(vault)
  assertFalse(memory.save("email","secret",setOf("one")))
  assertNull(memory.automatic("one"){_,_->fail("locked vault")})
  assertFalse(memory.clear())
 }
 @Test fun onlySafeReadsRetryOnceAndNeverResendMessages()=runTest {
  var reads=0;var renewals=0
  assertEquals("done",withMessageRenewal(true,{
   reads++;if(reads==1)throw MessagesAccessException("SSO_LOGIN_REQUIRED");"done"
  },{renewals++;true}))
  assertEquals(2,reads);assertEquals(1,renewals)
  var sends=0
  assertFailsWith<MessagesAccessException>{withMessageRenewal(false,{
   sends++;throw MessagesAccessException("SSO_LOGIN_REQUIRED")
  },{fail("send must not renew and replay")})}
  assertEquals(1,sends)
  reads=0;renewals=0
  assertFailsWith<MessagesAccessException>{withMessageRenewal(true,{
   reads++;throw MessagesAccessException("SSO_LOGIN_REQUIRED")
  },{renewals++;true})}
  assertEquals(2,reads);assertEquals(1,renewals)
 }
 @Test fun clearingDuringFailedRenewalCannotResurrectPassword()=runTest {
  val vault=MemoryVault();val memory=LoginMemory(vault)
  memory.save("email","secret",setOf("one"))
  assertFailsWith<IllegalStateException>{memory.automatic("one"){_,_->
   assertTrue(memory.clear());error("Invalid credentials")
  }}
  assertNull(vault.read())
 }
 @Test fun onlyAuthenticationFailuresTriggerDiaryRenewal() {
  assertTrue(needsDiaryLogin(io.github.szpontium.api.hebe.ExpiredTokenException("expired")))
  assertTrue(needsDiaryLogin(io.github.szpontium.api.hebe.HttpUnsuccessfulStatusException("401: denied")))
  assertFalse(needsDiaryLogin(io.github.szpontium.api.hebe.HttpUnsuccessfulStatusException("503: unavailable")))
  assertFalse(needsDiaryLogin(kotlinx.serialization.SerializationException("format")))
  assertTrue(messageNeedsLogin("API_OdebraneSkrzynka_HTTP_401"))
  assertFalse(messageNeedsLogin("API_OdebraneSkrzynka_HTTP_500"))
 }
 @Test fun sameLoginKeepsSiblingScopeButDifferentCredentialsDoNot() {
  val memory=LoginMemory(MemoryVault())
  memory.save("one","secret",setOf("first","second"))
  memory.save("one","secret",setOf("first"))
  assertTrue(memory.has("second"))
  memory.save("two","different",setOf("third"))
  assertFalse(memory.has("first"));assertTrue(memory.has("third"))
 }
}
