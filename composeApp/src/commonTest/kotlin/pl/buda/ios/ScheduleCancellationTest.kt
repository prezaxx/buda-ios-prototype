package pl.buda.ios
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import kotlin.test.*

class ScheduleCancellationTest {
 private fun lesson(sub:String,section:Section=Section.SCHEDULE):DiaryRow {
  val row=Json.parseToJsonElement("""{"Id":1,"DateAt":"2026-12-08","Subject":{"Name":"Matematyka"},"TeacherPrimary":{"DisplayName":"Planowy nauczyciel"},"TimeSlot":{"Start":"08:00","End":"08:45"},"Substitution":$sub}""").jsonObject
  return mapDiaryRow(section,row,"schedule")
 }
 @Test fun absentTeacherWithoutReplacementCancelsInsteadOfShowingGenericChange() {
  val value=lesson("""{"TeacherAbsenceReasonId":7,"TeacherPrimary":null,"TeacherAbsenceEffectName":"Uczniowie zwolnieni","ClassAbsence":false,"Change":{"Type":1}}""")
  assertEquals("Odwołane",value.badge)
  assertEquals(true,value.lesson?.cancelled)
  assertContains(value.detail,"Skutek nieobecności: Uczniowie zwolnieni")
  assertContains(value.detail,"Planowy nauczyciel")
 }
 @Test fun replacementTeacherKeepsLessonActiveAndAbsenceEffectVisible() {
  val value=lesson("""{"TeacherAbsenceReasonId":7,"TeacherPrimary":{"DisplayName":"Zastępujący nauczyciel"},"TeacherAbsenceEffectName":"Zastępstwo"}""")
  assertEquals(false,value.lesson?.cancelled)
  assertEquals("Zmiana / zastępstwo",value.badge)
  assertContains(value.detail,"Zastępujący nauczyciel")
  assertContains(value.detail,"Skutek nieobecności: Zastępstwo")
 }
 @Test fun explicitCancellationFlagsRemainSupported() {
  for(sub in listOf("""{"ClassAbsence":true}""","""{"Change":{"Type":2}}""","""{"TeacherAbsenceEffectName":"<b>Lekcja odwołana</b>"}""")) {
   val value=lesson(sub)
   assertEquals(true,value.lesson?.cancelled)
   assertEquals("Odwołane",value.badge)
  }
 }
 @Test fun secondaryAbsenceDoesNotCancelWholeLessonButShowsItsEffect() {
  val value=lesson("""{"TeacherSecondaryAbsenceReasonId":8,"TeacherSecondaryAbsenceEffectName":"Odwołana praca drugiego nauczyciela","TeacherSecondary2AbsenceEffectName":"Bez zastępstwa"}""")
  assertEquals(false,value.lesson?.cancelled)
  assertContains(value.detail,"Skutek nieobecności drugiego nauczyciela: Odwołana praca drugiego nauczyciela")
  assertContains(value.detail,"Skutek nieobecności trzeciego nauczyciela: Bez zastępstwa")
 }
 @Test fun notesAndSubstitutionEventArePreservedWithoutMarkup() {
  val value=lesson("""{"TeacherAbsenceEffectName":"<b>Opieka</b>","PupilNote":"<p>Biblioteka</p>","Reason":"Szkolenie","Description":"Do godziny 9","Event":"Zajęcia w bibliotece"}""")
  for(text in listOf("Skutek nieobecności: Opieka","Biblioteka","Szkolenie","Do godziny 9","Zajęcia w bibliotece"))assertContains(value.detail,text)
  assertFalse(value.detail.contains("<b>"));assertFalse(value.detail.contains("<p>"))
 }
 @Test fun extraLessonUsesItsTeacherFieldAndMissingReasonIsNotAbsence() {
  assertEquals(true,lesson("""{"TeacherAbsenceReasonId":5,"Teacher":null}""",Section.EXTRA).lesson?.cancelled)
  assertEquals(false,lesson("""{"TeacherAbsenceReasonId":5,"Teacher":{"DisplayName":"Zastępca"}}""",Section.EXTRA).lesson?.cancelled)
  assertEquals(false,lesson("""{"TeacherAbsenceReasonId":null,"TeacherPrimary":null}""").lesson?.cancelled)
 }
 @Test fun cancelledMappedLessonIsNotCurrentOrUpcomingOnDashboard() {
  val value=lesson("""{"TeacherAbsenceReasonId":7,"TeacherPrimary":null}""")
  assertNull(lessonSpotlight(listOf(value),LocalDateTime(2026,12,8,7,30)))
  assertNull(lessonPhase(value,LocalDateTime(2026,12,8,8,15)))
 }
}
