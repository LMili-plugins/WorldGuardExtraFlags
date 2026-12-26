package net.goldtreeservers.worldguardextraflags.lmili.scheduler;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Folia implementation: GlobalRegionScheduler for global work,
 * RegionScheduler / EntityScheduler for world state, AsyncScheduler for
 * off-tick work.
 *
 * <p>Only loaded after {@link PlatformDetector} confirms Folia, so the
 * Paper/Folia types referenced here never break a plain Bukkit server.</p>
 */
public final class FoliaSchedulerAdapter implements SchedulerAdapter {

    private final Plugin plugin;
    private final Set<Cancellable> tracked = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public FoliaSchedulerAdapter(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Platform platform() {
        return Platform.FOLIA;
    }

    @Override
    public void runGlobal(Runnable task) {
        Bukkit.getGlobalRegionScheduler().execute(plugin, task);
    }

    @Override
    public Cancellable runDelayed(Runnable task, long delayTicks) {
        return track(wrap(Bukkit.getGlobalRegionScheduler().runDelayed(
                plugin, scheduled -> task.run(), Math.max(1L, delayTicks))));
    }

    @Override
    public Cancellable runRepeating(Runnable task, long delayTicks, long periodTicks) {
        return track(wrap(Bukkit.getGlobalRegionScheduler().runAtFixedRate(
                plugin, scheduled -> task.run(),
                Math.max(1L, delayTicks), Math.max(1L, periodTicks))));
    }

    @Override
    public void runAt(Location location, Runnable task) {
        Bukkit.getRegionScheduler().execute(plugin, location, task);
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        entity.getScheduler().run(plugin, scheduled -> task.run(), null);
    }

    @Override
    public Cancellable runAsync(Runnable task) {
        return track(wrap(Bukkit.getAsyncScheduler().runNow(plugin, scheduled -> task.run())));
    }

    @Override
    public Cancellable runAsyncDelayed(Runnable task, long delayTicks) {
        return track(wrap(Bukkit.getAsyncScheduler().runDelayed(
                plugin, scheduled -> task.run(),
                Math.max(1L, delayTicks) * 50L, TimeUnit.MILLISECONDS)));
    }

    @Override
    public Cancellable runAsyncRepeating(Runnable task, long delayTicks, long periodTicks) {
        return track(wrap(Bukkit.getAsyncScheduler().runAtFixedRate(
                plugin, scheduled -> task.run(),
                Math.max(1L, delayTicks) * 50L, Math.max(1L, periodTicks) * 50L,
                TimeUnit.MILLISECONDS)));
    }

    @Override
    public Cancellable runDelayedForEntity(Entity entity, Runnable task, long delayTicks) {
        return track(wrap(entity.getScheduler().runDelayed(
                plugin, scheduled -> task.run(), null, Math.max(1L, delayTicks))));
    }

    @Override
    public Cancellable runRepeatingForEntity(Entity entity, Runnable task, long delayTicks, long periodTicks) {
        return track(wrap(entity.getScheduler().runAtFixedRate(
                plugin, scheduled -> task.run(), null,
                Math.max(1L, delayTicks), Math.max(1L, periodTicks))));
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

    private static Cancellable wrap(ScheduledTask task) {
        if (task == null) {
            // Entity already retired: task will never run.
            return new Cancellable() {
                @Override public void cancel() { }
                @Override public boolean isCancelled() { return true; }
            };
        }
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
