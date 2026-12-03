package simu.data;
import java.util.*;

public class TestRepository implements SimulationRepository {
    private ConfigSnapshot lastConfig = null;

    public void saveRun(String runId, List<PopulationSample> samples) {
        System.out.println("STUB saveRun " + runId + ": " + samples.size() + " samples");
    }
    public List<String> listRunIds(){
        return new ArrayList<>();
    }

    public List<PopulationSample> loadRun(String runId){
        return new ArrayList<>();
    }

    public void saveLastConfig(ConfigSnapshot config) {
        lastConfig = config;
        System.out.println("STUB saveLastConfig " + config.getValues());
    }
    public ConfigSnapshot loadLastConfig(){
        return lastConfig;
    }
}
