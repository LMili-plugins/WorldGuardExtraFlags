package net.goldtreeservers.worldguardextraflags.lmili.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bukkit / Paper implementation on top of {@code BukkitScheduler}.
 * Everything synchronous runs on the single main thread, so location and
 * entity affinity are no-ops here.
 */
public final class BukkitSchedulerAdapter implements SchedulerAdapter {

    private final Plugin plugin;
    private final Platform platform;
    private final Set<Cancellable> tracked = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public BukkitSchedulerAdapter(Plugin plugin, Platform platform) {
        this.plugin = plugin;
        this.platform = platform;
    }

    @Override
    public Platform platform() {
        return platform;
    }

    @Override
    public void runGlobal(Runnable task) {
        Bukkit.getScheduler().runTask(plugin, task);
    }

    @Override
    public Cancellable runDelayed(Runnable task, long delayTicks) {
        return track(wrap(Bukkit.getScheduler().runTaskLater(plugin, task, Math.max(0L, delayTicks))));
    }

    @Override
    public Cancellable runRepeating(Runnable task, long delayTicks, long periodTicks) {
        return track(wrap(Bukkit.getScheduler().runTaskTimer(
                plugin, task, Math.max(0L, delayTicks), Math.max(1L, periodTicks))));
    }

    @Override
    public void runAt(Location location, Runnable task) {
        runGlobal(task);
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        runGlobal(task);
    }

    @Override
    public Cancellable runAsync(Runnable task) {
        return track(wrap(Bukkit.getScheduler().runTaskAsynchronously(plugin, task)));
    }

    @Override
    public Cancellable runAsyncDelayed(Runnable task, long delayTicks) {
        return track(wrap(Bukkit.getScheduler().runTaskLaterAsynchronously(
                plugin, task, Math.max(0L, delayTicks))));
    }

    @Override
    public Cancellable runAsyncRepeating(Runnable task, long delayTicks, long periodTicks) {
        return track(wrap(Bukkit.getScheduler().runTaskTimerAsynchronously(
                plugin, task, Math.max(0L, delayTicks), Math.max(1L, periodTicks))));
    }

    @Override
    public Cancellable runDelayedForEntity(Entity entity, Runnable task, long delayTicks) {
        return runDelayed(task, delayTicks);
    }

    @Override
    public Cancellable runRepeatingForEntity(Entity entity, Runnable task, long delayTicks, long periodTicks) {
        return runRepeating(task, delayTicks, periodTicks);
    }

    @Override
    public void cancelAll() {
        for (Cancellable task : tracked) {
            task.cancel();
        }
        tracked.clear();
    }

    private Cancellable track(Cancellable task) {
        tracked.add(task);
        return task;
    }

    private static Cancellable wrap(BukkitTask task) {
        return new Cancellable() {
            @Override
            public void cancel() {
                task.cancel();
            }

            @Override
            public boolean isCancelled() {
                return task.isCancelled();
            }
        };
    }
}
