package org.universidadJPA.controller;

import org.universidadJPA.data.DataSeed;
import org.universidadJPA.dto.SeedResponseDTO;
import org.universidadJPA.exceptions.ReglaNegocioException;
import org.universidadJPA.util.EnvConfig;

public class SeedController {

    private final DataSeed dataSeed;

    public SeedController() {
        this(new DataSeed());
    }

    public SeedController(DataSeed dataSeed) {
        this.dataSeed = dataSeed;
    }

    public SeedResponseDTO ejecutarSeed() {
        String allowSeed = EnvConfig.get("ALLOW_SEED");
        if ("false".equalsIgnoreCase(allowSeed)) {
            throw new ReglaNegocioException("El endpoint /seed se encuentra deshabilitado por configuracion (ALLOW_SEED=false).");
        }
        return dataSeed.ejecutarSeed();
    }
}
