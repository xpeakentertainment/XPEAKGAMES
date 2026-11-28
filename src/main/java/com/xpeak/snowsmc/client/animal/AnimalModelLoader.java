package com.xpeak.snowsmc.client.animal;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Lee los modelos de animales (assets/snowsmc/animal_models/ID.json, generados con tools/gen_animals.py). */
public final class AnimalModelLoader {
    public static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "animal/" + id), "main");
    }

    /** Partes (nombre -> ruta desde la raiz) para poder encontrarlas despues de hornear el modelo. */
    public static final Map<String, Map<String, List<String>>> PATHS = new HashMap<>();

    public static LayerDefinition load(String id) {
        JsonObject root;
        try (InputStream in = AnimalModelLoader.class.getResourceAsStream("/assets/snowsmc/animal_models/" + id + ".json")) {
            if (in == null) throw new IllegalStateException("Falta el modelo de " + id);
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            SnowsMod.LOGGER.error("No se pudo leer el modelo de {}", id, e);
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().addBox(-4, 16, -4, 8, 8, 8), PartPose.ZERO);
            return LayerDefinition.create(mesh, 64, 32);
        }
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> defs = new HashMap<>();
        Map<String, List<String>> paths = new LinkedHashMap<>();
        JsonArray parts = root.getAsJsonArray("parts");
        // los padres siempre van antes que sus hijos en el JSON
        for (JsonElement el : parts) {
            JsonObject p = el.getAsJsonObject();
            String name = p.get("name").getAsString();
            String parent = p.get("parent").getAsString();
            PartDefinition parentDef = parent.isEmpty() ? mesh.getRoot() : defs.get(parent);
            List<String> path = new ArrayList<>(parent.isEmpty() ? List.of() : paths.get(parent));
            path.add(name);
            CubeListBuilder cubes = CubeListBuilder.create();
            for (JsonElement ce : p.getAsJsonArray("cubes")) {
                JsonArray c = ce.getAsJsonArray();
                cubes.texOffs(c.get(0).getAsInt(), c.get(1).getAsInt());
                cubes.mirror(c.get(8).getAsInt() == 1);
                cubes.addBox(c.get(2).getAsFloat(), c.get(3).getAsFloat(), c.get(4).getAsFloat(),
                        c.get(5).getAsFloat(), c.get(6).getAsFloat(), c.get(7).getAsFloat());
            }
            JsonArray pv = p.getAsJsonArray("pivot"), rt = p.getAsJsonArray("rot");
            PartDefinition def = parentDef.addOrReplaceChild(name, cubes, PartPose.offsetAndRotation(
                    pv.get(0).getAsFloat(), pv.get(1).getAsFloat(), pv.get(2).getAsFloat(),
                    rt.get(0).getAsFloat(), rt.get(1).getAsFloat(), rt.get(2).getAsFloat()));
            defs.put(name, def);
            paths.put(name, path);
        }
        PATHS.put(id, paths);
        return LayerDefinition.create(mesh, root.get("tw").getAsInt(), root.get("th").getAsInt());
    }

    private AnimalModelLoader() {}
}
