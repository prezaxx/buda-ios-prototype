package pl.buda.ios
import kotlinx.coroutines.flow.MutableStateFlow
object NativeNavigation {
 val sessionRenewalRequests=MutableStateFlow(0)
 fun renewSession() { sessionRenewalRequests.value+=1 }
 val unreadCount=MutableStateFlow(0)
 fun setUnreadCount(count:Int) { unreadCount.value=count.coerceAtLeast(0) }
 val notificationRequests=MutableStateFlow(0)
 fun openNotifications() { notificationRequests.value+=1 }
}
