package ua.cpg;

import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;

@journeymap.api.v2.common.JourneyMapPlugin(apiVersion = "2.0.0")
public final class JourneyMapPlugin implements IClientPlugin {
    static IClientAPI api;

    public void initialize(IClientAPI clientApi) {
        api = clientApi;
    }

    public String getModId() {
        return "coreprotectgui";
    }
}
