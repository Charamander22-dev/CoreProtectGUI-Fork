package journeymap.api.v2.client;

public interface IClientPlugin {
    void initialize(IClientAPI clientApi);
    String getModId();
}
