package net.goldtreeservers.worldguardextraflags.lmili.scheduler;

/**
 * A repeating task that can cancel itself from inside run(),
 * replacing BukkitRunnable / UniversalRunnable self-cancellation.
 */
public abstract class SelfCancellableRunnable implements Runnable {

    private volatile Cancellable task;

    public final void startRepeating(SchedulerAdapter scheduler, long delayTicks, long periodTicks) {
        this.task = scheduler.runRepeating(this, delayTicks, periodTicks);
    }

    public final void cancel() {
        Cancellable current = this.task;
        if (current != null) {
            current.cancel();
        }
    }

    public final boolean isCancelled() {
        Cancellable current = this.task;
        return current != null && current.isCancelled();
    }
}
