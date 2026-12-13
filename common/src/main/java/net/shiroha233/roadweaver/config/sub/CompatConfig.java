package net.shiroha233.roadweaver.config.sub;

// optional mod compat, only does anything when that mod is installed
public final class CompatConfig implements SubConfig {
    // dynamic waters: keep structures it would cancel for being in a river
    private boolean dynamicWatersKeepStructures = true;
    // dynamic waters: bridge its rivers
    private boolean dynamicWatersBridges = true;

    @Override
    public void sanitize() {
    }

    @Override
    public CompatConfig snapshot() {
        CompatConfig copy = new CompatConfig();
        copy.dynamicWatersKeepStructures = this.dynamicWatersKeepStructures;
        copy.dynamicWatersBridges = this.dynamicWatersBridges;
        return copy;
    }

    public boolean dynamicWatersKeepStructures() { return dynamicWatersKeepStructures; }
    public void setDynamicWatersKeepStructures(boolean v) { this.dynamicWatersKeepStructures = v; }
    public boolean dynamicWatersBridges() { return dynamicWatersBridges; }
    public void setDynamicWatersBridges(boolean v) { this.dynamicWatersBridges = v; }
}
