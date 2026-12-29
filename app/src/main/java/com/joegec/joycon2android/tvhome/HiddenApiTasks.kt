package com.joegec.joycon2android.tvhome

import android.annotation.SuppressLint
import android.app.ActivityManager.RunningTaskInfo
import android.app.TaskInfo
import android.os.Build
import androidx.annotation.RequiresApi

/** Works only as the shell user, in a process of its own: apps can't reach these APIs. */
@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("PrivateApi", "BlockedPrivateApi", "SoonBlockedPrivateApi", "DiscouragedPrivateApi")
class HiddenApiTasks : AndroidTasks {

    private val manager = Class.forName("android.app.ActivityTaskManager")
    private val transaction = Class.forName("android.window.WindowContainerTransaction")
    private val organizer = Class.forName("android.window.WindowOrganizer")

    override fun all(): List<AndroidTask> {
        val instance = manager.getMethod("getInstance").invoke(null)
        val tasks = manager.getMethod("getTasks", Int::class.java).invoke(instance, MAX_TASKS) as List<*>
        return tasks.filterIsInstance<RunningTaskInfo>().map(::describe)
    }

    override fun setHidden(task: AndroidTask, hidden: Boolean) {
        val change = transaction.getConstructor().newInstance()
        transaction.getMethod("setHidden", Class.forName("android.window.WindowContainerToken"), Boolean::class.java)
            .invoke(change, task.token, hidden)
        organizer.getMethod("applyTransaction", transaction).invoke(organizer.getConstructor().newInstance(), change)
    }

    override fun moveToDisplay(task: AndroidTask, displayId: Int) {
        val service = manager.getMethod("getService").invoke(null)
        Class.forName("android.app.IActivityTaskManager")
            .getMethod("moveRootTaskToDisplay", Int::class.java, Int::class.java)
            .invoke(service, task.id, displayId)
    }

    private fun describe(info: RunningTaskInfo) = AndroidTask(
        id = field(info, "taskId") as Int,
        displayId = field(info, "displayId") as Int,
        visible = field(info, "isVisible") as Boolean,
        home = field(info, "topActivityType") == ACTIVITY_TYPE_HOME,
        fullscreen = TaskInfo::class.java.getMethod("getWindowingMode").invoke(info) == WINDOWING_MODE_FULLSCREEN,
        packageName = info.baseActivity?.packageName,
        token = field(info, "token"),
    )

    private fun field(info: TaskInfo, name: String): Any = TaskInfo::class.java.getField(name).get(info)!!

    private companion object {
        const val MAX_TASKS = 100
        const val ACTIVITY_TYPE_HOME = 2
        const val WINDOWING_MODE_FULLSCREEN = 1
    }
}
