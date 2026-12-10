package pl.buda.ios
import kotlinx.serialization.Serializable
import com.fleeksoft.ksoup.Ksoup
import io.github.szpontium.api.hebe.SzpontHebeCeApi
import io.github.szpontium.api.hebe.models.Account
import kotlinx.serialization.json.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

enum class Section(val label:String,val dated:Boolean=false) {
 HOME("Start"), NOTIFICATIONS("Powiadomienia"), MESSAGES("Wiadomości"), GRADES("Oceny"), SCHEDULE("Plan lekcji",true), PRESENCE("Frekwencja",true),
 EXAMS("Sprawdziany",true), HOMEWORK("Zadania domowe",true), NOTES("Pochwały i uwagi"),
 ANNOUNCEMENTS("Ogłoszenia"), SUMMARY("Średnie i końcowe"), MEETINGS("Zebrania",true), INFO("Informacje"),
 EXTRA("Dodatkowe zajęcia",true), PLANNED("Lekcje planowane",true), MEALS("Jadłospis",true), TEACHERS("Nauczyciele"), SURVEYS("Ankiety")
}
@Serializable data class DiaryLink(val title:String,val url:String)
@Serializable data class LessonInfo(val start:String,val end:String,val room:String,val cancelled:Boolean)
@Serializable data class DiaryRow(val key:String,val title:String,val detail:String,val date:String="",val badge:String="",val links:List<DiaryLink> = emptyList(),val lesson:LessonInfo?=null)
@Serializable data class DiaryResult(val rows:List<DiaryRow>,val warning:String?=null)
class DiaryFormatException:Exception("UnsupportedDiaryFormat")
internal fun JsonObject.obj(key:String)=this[key] as? JsonObject
internal fun JsonObject.text(key:String)=(this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
internal fun JsonObject.flag(key:String)=(this[key] as? JsonPrimitive)?.booleanOrNull==true
internal fun plain(value:String)=Ksoup.parse(value.replace(Regex("(?i)<br\\s*/?>"),"\n")).text()
private fun employee(value:JsonObject?):String=value?.text("DisplayName")?.ifBlank {
 listOf(value.text("Name"),value.text("Surname")).filter { it.isNotBlank() }.joinToString(" ")
}.orEmpty()
private fun details(vararg values:String)=values.filter { it.isNotBlank() }.joinToString("\n")
private fun attachments(row:JsonObject):List<DiaryLink> = (row["Attachments"] as? JsonArray).orEmpty().mapNotNull {
 val a=it as? JsonObject ?: return@mapNotNull null
 val url=a.text("Link")
 if(url.startsWith("https://",true)) DiaryLink(a.text("Name").ifBlank { "Załącznik" },url) else null
}
internal fun mapDiaryRow(section:Section,row:JsonObject,source:String):DiaryRow {
 val id=row.text("Id").ifBlank { throw DiaryFormatException() }
 val key="$source:$id"
 val subject=row.obj("Subject")?.text("Name").orEmpty()
 val content=plain(row.text("Content"))
 val author=employee(row.obj("Creator") ?: row.obj("Sender"))
 return when(section) {
 Section.SCHEDULE, Section.EXTRA -> {
  val sub=row.obj("Substitution")
  fun effective(name:String)=sub?.obj(name) ?: row.obj(name)
  val slot=effective("TimeSlot")
  val date=sub?.text("DateAt")?.ifBlank { null } ?: row.text("DateAt")
  val time=details(slot?.text("Start").orEmpty(),slot?.text("End").orEmpty()).replace("\n"," – ")
  // Match the SDK cancellation rule: an absent primary teacher without a replacement.
  // Never infer that the whole lesson is cancelled from a secondary teacher's absence.
  val absentWithoutReplacement=sub?.let {
   it.text("TeacherAbsenceReasonId").toIntOrNull()!=null && it.obj("TeacherPrimary")==null && it.obj("Teacher")==null
  }==true
  val cancelled=sub?.flag("ClassAbsence")==true || absentWithoutReplacement || sub?.obj("Change")?.text("Type")=="2" || sub?.text("TeacherAbsenceEffectName")?.let(::plain)?.contains("odwołan",true)==true
  val title=effective("Subject")?.text("Name").orEmpty().ifBlank { row.text("ExtraDescription").ifBlank { "Zajęcia" } }
  val room=if(sub?.flag("NoRoom")==true) "" else effective("Room")?.text("Code").orEmpty()
  val absenceEffects=listOf(
   "TeacherAbsenceEffectName" to "Skutek nieobecności",
   "TeacherSecondaryAbsenceEffectName" to "Skutek nieobecności drugiego nauczyciela",
   "TeacherSecondary2AbsenceEffectName" to "Skutek nieobecności trzeciego nauczyciela"
  ).mapNotNull { (field,label) ->
   sub?.text(field)?.let(::plain)?.takeIf { it.isNotBlank() }?.let { "$label: $it" }
  }.joinToString("\n")
  val note=(listOf("PupilNote","Reason","Description","Event").map { sub?.text(it).orEmpty() }+row.text("Event"))
   .map(::plain).filter { it.isNotBlank() }.distinct().joinToString("\n")
  val original=if(sub!=null) details(row.text("DateAt"),row.obj("TimeSlot")?.text("Start").orEmpty(),row.obj("Subject")?.text("Name").orEmpty()) else ""
  DiaryRow(key,title,details(time,employee(effective("TeacherPrimary") ?: effective("Teacher")),if(room.isNotBlank()) "Sala: $room" else "",absenceEffects,note,if(original.isNotBlank()) "Pierwotnie: $original" else ""),date,if(cancelled) "Odwołane" else if(sub!=null) "Zmiana / zastępstwo" else "",lesson=LessonInfo(slot?.text("Start").orEmpty(),slot?.text("End").orEmpty(),room,cancelled))
 }
 Section.PRESENCE -> {
  val type=row.obj("PresenceType");val slot=row.obj("TimeSlot")
  DiaryRow(key,type?.text("Name").orEmpty().ifBlank { "Nieopisany wpis frekwencji" },details(slot?.text("Display").orEmpty(),slot?.text("Start").orEmpty(),type?.text("CategoryName").orEmpty()),row.text("DayAt"),type?.text("Symbol").orEmpty())
 }
 Section.EXAMS -> DiaryRow(key,subject.ifBlank { "Sprawdzian" },details(content,author),row.text("DeadlineAt"),row.text("Type"))
 Section.HOMEWORK -> DiaryRow(key,subject.ifBlank { "Zadanie domowe" },details(content,author,if(row.flag("IsAnswerRequired")) "Wymagana odpowiedź — dodaj ją w dzienniku szkoły." else ""),row.text("DeadlineAt"),links=attachments(row))
 Section.NOTES -> DiaryRow(key,row.obj("Category")?.text("Name").orEmpty().ifBlank { "Uwaga" },details(content,author,row.text("Points").let { if(it.isBlank()) "" else "Punkty: $it" }),row.text("ValidAt"),if(row.flag("Positive")) "Pozytywna" else "")
 Section.ANNOUNCEMENTS -> DiaryRow(key,row.text("Title").ifBlank { "Ogłoszenie" },details(content,author),row.text("From"),links=attachments(row))
 Section.SUMMARY -> if(source.contains("average")) DiaryRow(key,subject,details("Średnia: "+row.text("Average").ifBlank { "nie podano" },row.text("Points").let { if(it.isBlank()) "" else "Punkty: $it" }),badge="Średnia szkoły")
 else DiaryRow(key,subject,details("Przewidywana: "+row.text("Entry_1").ifBlank { "nie podano" },"Końcowa: "+row.text("Entry_2").ifBlank { "nie podano" },row.text("Entry_3").let { if(it.isBlank()) "" else "Dodatkowy wpis szkoły: $it" }),badge="Klasyfikacja")
 Section.MEETINGS -> DiaryRow(key,row.text("Why").ifBlank { "Zebranie" },details(plain(row.text("Agenda")),row.text("Where"),plain(row.text("AdditionalInfo")),row.text("Online")),row.text("DateAt"))
 Section.INFO -> DiaryRow(key,row.text("Topic").ifBlank { "Informacja szkoły" },content,row.text("DateAt"))
 Section.PLANNED -> DiaryRow(key,subject.ifBlank { "Lekcja planowana" },details(plain(row.text("Topic")),employee(row.obj("TeacherPrimary")),plain(row.text("Note")),row.obj("TimeSlot")?.text("Start").orEmpty()),row.text("DayAt"),if(row.flag("Replacement")) "Zastępstwo" else "")
 Section.MEALS -> DiaryRow(key,row.text("MealName").ifBlank { "Posiłek" },details(plain(row.text("Dishes")),(row["Entires"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.text("Name") }.joinToString("\n")),row.text("DateAt").ifBlank { row.text("DayAt") },row.text("DietName"))
 Section.TEACHERS -> DiaryRow(key,employee(row).ifBlank { "Nauczyciel" },plain(row.text("Description")))
 Section.HOME, Section.NOTIFICATIONS, Section.SURVEYS, Section.GRADES, Section.MESSAGES -> throw DiaryFormatException()
 }
}
internal suspend fun fetchDiary(api:SzpontHebeCeApi,account:Account,section:Section,period:Int?,from:String,to:String):DiaryResult {
 val endpoints=when(section) {
 Section.SCHEDULE -> listOf("mobile/schedule/withchanges/byPupil","mobile/schedule/extra/withchanges/byPupil")
 Section.EXTRA -> listOf("mobile/schedule/extra/withchanges/byPupil")
 Section.MEETINGS -> listOf("mobile/meetings/byPupil")
 Section.INFO -> listOf("mobile/school/info")
 Section.PLANNED -> listOf("mobile/lesson/planned/byPupil")
 Section.MEALS -> listOf("mobile/eatery")
 Section.TEACHERS -> listOf("mobile/teacher/byPeriod")
 Section.PRESENCE -> listOf("mobile/presence/extra/byPupil")
 Section.EXAMS -> listOf("mobile/exam/byPupil")
 Section.HOMEWORK -> listOf("mobile/homework/byPupil")
 Section.NOTES -> listOf("mobile/note/byPupil")
 Section.ANNOUNCEMENTS -> listOf("mobile/announcement/byPupil")
 Section.SUMMARY -> listOf("mobile/grade/average/byPupil","mobile/grade/summary/byPupil")
 else -> error("UseGradesReader")
 }
 if(section in listOf(Section.SUMMARY,Section.TEACHERS) && period==null) return DiaryResult(emptyList(),"Brak okresu oceniania dla tego konta.")
 val output=mutableListOf<DiaryRow>();val errors=mutableListOf<String>()
 for(endpoint in endpoints) {
  try {
   val rows=collectPages(500,{ row:JsonObject -> row.text("Id").toIntOrNull() ?: throw DiaryFormatException() }) { last ->
    val query=mutableMapOf<String,Any?>("pupilId" to account.pupil.id,"lastId" to last,"pageSize" to 500)
    if(section.dated) { query["dateFrom"]=from;query["dateTo"]=to }
    if(section==Section.MEETINGS) { query.remove("dateFrom");query.remove("dateTo");query["from"]=from }
    if(section==Section.MEALS) query["full"]=true
    if(section==Section.TEACHERS) query["periodId"]=period
    if(section in listOf(Section.MEETINGS,Section.INFO,Section.PLANNED,Section.EXTRA,Section.MEALS,Section.TEACHERS)) query["lastSyncDate"]="1970-01-01 01:00:00"
    if(section in listOf(Section.SCHEDULE,Section.PRESENCE,Section.EXAMS,Section.HOMEWORK,Section.NOTES)) query["lastSyncDate"]="1970-01-01 01:00:00"
    if(section==Section.ANNOUNCEMENTS) { query["unitId"]=account.unit.id;query["view"]=6 }
    if(section==Section.SUMMARY) { query["unitId"]=account.unit.id;query["periodId"]=period;if(endpoint.contains("average")) query["scope"]="auto" }
    val payload=api.readDiaryPayload(account.unit.restUrl,account.pupil.id,endpoint,query)
    val array=payload as? JsonArray ?: throw DiaryFormatException()
    array.map { item ->
     val row=item as? JsonObject ?: throw DiaryFormatException()
     val pupil=row["PupilId"] ?: row["IdPupil"]
     if(pupil!=null && pupil !is JsonNull && (pupil as? JsonPrimitive)?.intOrNull!=account.pupil.id) throw DiaryFormatException()
     row
    }
   }
   output += rows.map { mapDiaryRow(section,it,endpoint) }
  } catch(e:CancellationException) { throw e }
    catch(e:Exception) { currentCoroutineContext().ensureActive(); errors += safeError(e,if(endpoint.contains("extra")) "zajęcia dodatkowe" else if(endpoint.contains("average")) "średnie" else section.label) }
 }
 val filtered=if(section==Section.MEETINGS) output.filter { it.date.take(10)<=to } else output
 val sorted=if(section in listOf(Section.NOTES,Section.ANNOUNCEMENTS,Section.PRESENCE)) filtered.sortedByDescending { it.date } else filtered.sortedWith(compareBy({it.date},{it.detail},{it.title}))
 return DiaryResult(sorted,errors.takeIf { it.isNotEmpty() }?.joinToString("\n"))
}
