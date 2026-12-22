package net.shiroha233.roadweaver.config.sub;

// optional mod compat, only does anything when that mod is installed
public final class CompatConfig implements SubConfig {
    // dynamic waters: keep structures it would cancel for being in a river, leaves them on pillars
    private boolean dynamicWatersForceStructures = false;
    // dynamic waters: bridge its rivers
    private boolean dynamicWatersBridges = true;

    @Override
    public void sanitize() {
    }

    @Override
    public CompatConfig snapshot() {
        CompatConfig copy = new CompatConfig();
        copy.dynamicWatersForceStructures = this.dynamicWatersForceStructures;
        copy.dynamicWatersBridges = this.dynamicWatersBridges;
        return copy;
    }

    public boolean dynamicWatersForceStructures() { return dynamicWatersForceStructures; }
    public void setDynamicWatersForceStructures(boolean v) { this.dynamicWatersForceStructures = v; }
    public boolean dynamicWatersBridges() { return dynamicWatersBridges; }
    public void setDynamicWatersBridges(boolean v) { this.dynamicWatersBridges = v; }
}
