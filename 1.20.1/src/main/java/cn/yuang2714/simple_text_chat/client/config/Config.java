package cn.yuang2714.simple_text_chat.client.config;

import java.nio.file.Path;
import java.util.Optional;

import org.apache.commons.lang3.tuple.Pair;

import cn.yuang2714.simple_text_chat.client.core.RecognizationManager;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.loading.FMLPaths;

public class Config {
    public static Path getModelStorageFolder() {
        return Path.of(HOLDER.modelStoragePath.get().replace("${GAME_DIR}", FMLPaths.GAMEDIR.get().toAbsolutePath().toString()));
    }

    public static void setModelStorageFolder(Path modelStorageFolder) {
        HOLDER.modelStoragePath.set(
                modelStorageFolder.toFile().getAbsolutePath()
                                  .replace(
                                          FMLPaths.GAMEDIR.get().toAbsolutePath().toString(),
                                          "${GAME_DIR}"
                                  )
        );
    }

    public static RecognizationMode getMode() {
        return HOLDER.mode.get();
    }

    public static void setMode(RecognizationMode recognizationMode) {
        HOLDER.mode.set(recognizationMode);
    }

    public static boolean isSetup() {
        return HOLDER.isSetup.get();
    }

    public static void setSetup(boolean setup) {
        HOLDER.isSetup.set(setup);
    }

    public static ModelLanguage getModelLanguage() {
        return HOLDER.lang.get();
    }

    public static void setModelLanguage(ModelLanguage language) {
        HOLDER.lang.set(language);
    }

    public static Optional<String> getModelDictionary() {
        String value = HOLDER.modelDictionary.get();
        if (value.equals("[]")) return Optional.empty();
        else return Optional.of(value);
    }

    public static void setModelDictionary(String dictionary) {
        HOLDER.modelDictionary.set(dictionary);
    }

    public static String getMicrophoneName() {
        return HOLDER.microphoneName.get();
    }

    public static void setMicrophoneName(String name) {
        HOLDER.microphoneName.set(name);
    }

    public static float getSampleRate() {
        return HOLDER.sampleRate.get().floatValue();
    }

    public static void setSampleRate(float rate) {
        HOLDER.sampleRate.set((double) rate);
        RecognizationManager.refreshInfo();
    }

    public static int getBufferLength() {
        return HOLDER.bufferLength.get();
    }

    public static void setBufferLength(int length) {
        HOLDER.bufferLength.set(length);
    }

    private static final Holder HOLDER;
    public static final ForgeConfigSpec CONFIG_SPEC;

    static {
        final Pair<Holder, ForgeConfigSpec> specPair =
                new ForgeConfigSpec.Builder().configure(Holder::new);

        HOLDER = specPair.getLeft();
        CONFIG_SPEC = specPair.getRight();
    }

    private static class Holder {
        public final ForgeConfigSpec.ConfigValue<String> modelStoragePath;
        public final ForgeConfigSpec.EnumValue<RecognizationMode> mode;
        public final ForgeConfigSpec.BooleanValue isSetup;
        public final ForgeConfigSpec.EnumValue<ModelLanguage> lang;
        public final ForgeConfigSpec.ConfigValue<String> modelDictionary;
        public final ForgeConfigSpec.ConfigValue<String> microphoneName;
        public final ForgeConfigSpec.DoubleValue sampleRate;
        public final ForgeConfigSpec.IntValue bufferLength;

        Holder(ForgeConfigSpec.Builder builder) {
            builder.comment("Configs for Simple Text Chat").push("SimpleTextChat");

            modelStoragePath = builder
                    .comment("The storage folder of recognization model.\n'${GAME_DIR}' will be replaced to game directory.")
                            .define("modelStoragePath", "");

            mode = builder
                    .comment("Recognization Mode.")
                            .defineEnum("recognizationMode", RecognizationMode.AUTO_DETECT);

            isSetup = builder
                    .comment("Whether mod has setup.")
                            .define("isSetup", false);

            microphoneName = builder
                    .comment("The name of the microphone device used for recognization.\n'DEFAULT' means the system default microphone.")
                            .define("microphoneName", "DEFAULT");

            builder.pop();
            builder.comment("Configs for the Model").push("Model");

            lang = builder
                    .comment("Recognization Language.")
                            .defineEnum("recognizationLanguage", ModelLanguage.CHINESE);

            modelDictionary = builder
                    .comment("The dictionary of model, formatted in JSON List format.\n" +
                                     "WARNING: If you use small models, it will REPLACE the result by dictionary," +
                                     " and large models won't work with dictionary.")
                            .define("modelDictionary", "[]");

            sampleRate = builder
                    .comment("The sample rate of the audio format.")
                            .defineInRange("sampleRate", 44100.0, 8000.0, 192000.0);

            bufferLength = builder
                    .comment("The size of the audio buffer, in bytes.")
                            .defineInRange("bufferLength", 4096, 512, 65536);

            builder.pop();
        }
    }
}
