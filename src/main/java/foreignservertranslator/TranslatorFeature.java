package foreignservertranslator;

import arc.Core;
import arc.Events;
import arc.struct.ObjectMap;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import arc.util.Log;
import arc.util.Strings;
import mindustry.Vars;
import mindustry.game.EventType.ClientPreConnectEvent;
import mindustry.game.EventType.PlayerChatEvent;
import mindustry.game.EventType.Trigger;
import mindustry.gen.Player;
import mindustry.ui.dialogs.JoinDialog;
import mindustry.ui.fragments.TranslatorChatFragment;
import mindustry.ui.fragments.TranslatorChatFragment.TranslationSlot;

import java.util.Locale;

public final class TranslatorFeature{
    public static final String baseUrlKey = "fst.baseUrl";
    public static final String apiKeyKey = "fst.apiKey";
    public static final String modelKey = "fst.model";
    public static final String incomingLanguageKey = "fst.incomingLanguage";
    public static final String outgoingLanguageKey = "fst.outgoingLanguage";
    public static final String contextMessagesKey = "fst.contextMessages";
    public static final String bundleHintsKey = "fst.bundleHints";
    private static final String serversKey = "fst.foreignServers";
    private static final int maxStoredContext = 40;

    private static final ObjectMap<String, String> languageAliases = new ObjectMap<>();
    private static final Seq<ChatEntry> chatHistory = new Seq<>();
    private static ObjectSet<String> foreignServers;
    private static String selectedServerKey;
    private static boolean initialized;

    private TranslatorFeature(){
    }

    public static void init(){
        if(initialized) return;
        initialized = true;

        Core.settings.defaults(baseUrlKey, "");
        Core.settings.defaults(apiKeyKey, "");
        Core.settings.defaults(modelKey, "gpt-4o-mini");
        Core.settings.defaults(incomingLanguageKey, "zh-Hans");
        Core.settings.defaults(outgoingLanguageKey, "en");
        Core.settings.defaults(contextMessagesKey, 3);
        Core.settings.defaults(bundleHintsKey, false);

        alias("EN", "en", "US", "UK", "GB");
        alias("JA", "ja", "JP", "JR");
        alias("RU", "ru");
        alias("ZH", "zh-Hans", "CN");
        alias("TW", "zh-Hant", "HK");
        alias("KO", "ko", "KR");
        alias("DE", "de");
        alias("FR", "fr");
        alias("ES", "es");
        alias("PT", "pt", "BR");
        alias("IT", "it");
        alias("TR", "tr");
        alias("PL", "pl");
        alias("TH", "th");
        alias("VI", "vi");
        alias("ID", "id");
        alias("AR", "ar");

        foreignServers = Core.settings.getJson(serversKey, ObjectSet.class, String.class, ObjectSet::new);

        Events.on(ClientPreConnectEvent.class, event -> {
            if(event.host != null){
                selectedServerKey = serverKey(event.host.address, event.host.port);
            }
        });

        Events.on(PlayerChatEvent.class, event -> onPlayerMessage(event.player, event.message));
    }

    public static void installJoinDialogButtons(){
        JoinDialogButtonPatcher.install();
    }

    public static void selectServer(String key){
        selectedServerKey = key;
    }

    public static boolean isCurrentServerForeign(){
        return selectedServerKey != null && isForeign(selectedServerKey);
    }

    public static boolean isForeign(String key){
        return foreignServers != null && foreignServers.contains(key);
    }

    public static void toggleForeign(String key){
        if(foreignServers == null) foreignServers = new ObjectSet<>();
        if(!foreignServers.remove(key)){
            foreignServers.add(key);
        }
        Core.settings.putJson(serversKey, String.class, foreignServers);
    }

    public static String serverKey(String ip, int port){
        return ip.toLowerCase(Locale.ROOT) + ":" + port;
    }

    public static OutgoingMessage parseOutgoing(String message){
        String prefix = "";
        String body = message;
        if(body.startsWith("/t ") || body.startsWith("/a ")){
            prefix = body.substring(0, 3);
            body = body.substring(3).trim();
        }else if(body.startsWith("/")){
            return new OutgoingMessage(message, "", null, false);
        }

        String target = Core.settings.getString(outgoingLanguageKey, "en").trim();
        String overrideToken = null;
        LanguageOverride override = parseLanguageOverride(body);
        if(override != null){
            target = override.language;
            body = override.body;
            overrideToken = override.token;
        }
        return new OutgoingMessage(prefix, body, target.isEmpty() ? "en" : target, true, overrideToken);
    }

    public static TranslationContext buildTranslationContext(String currentMessage){
        Seq<ChatEntry> entries = contextSnapshot();
        Seq<String> bundleHints = Core.settings.getBool(bundleHintsKey, false) ? findBundleHints(currentMessage, entries) : new Seq<>();
        return new TranslationContext(entries, bundleHints);
    }

    public static TranslationContext buildOutgoingTranslationContext(String currentMessage, OutgoingMessage outgoing){
        TranslationContext context = buildTranslationContext(currentMessage);
        if(outgoing != null && outgoing.overrideToken != null){
            return context.withOutgoingOverride(outgoing.overrideToken, outgoing.targetLanguage);
        }
        return context;
    }

    public static void recordOwnMessage(String message){
        String name = Vars.player == null ? "You" : safeSpeaker(Vars.player.plainName());
        recordChat(name.isEmpty() ? "You" : name, message);
    }

    public static String renderMarkup(String value){
        if(value == null) return "";
        return value.replace('\n', ' ').replace('\r', ' ').trim();
    }

    public static String translateFailed(){
        return Core.bundle.get("fst.translate.failed", "[scarlet]Translation failed; message was not sent.[]");
    }

    private static void onPlayerMessage(Player sender, String message){
        if(!isCurrentServerForeign() || sender == null || sender == Vars.player || message == null || message.trim().isEmpty()) return;

        String target = Core.settings.getString(incomingLanguageKey, "zh-Hans").trim();
        TranslationContext context = buildTranslationContext(message);
        String speaker = safeSpeaker(sender.plainName());
        recordChat(speaker, message);
        TranslationSlot slot = reserveIncomingSlot(speaker, message);
        TranslationService.translate(message, target.isEmpty() ? "zh-Hans" : target, context, translated -> {
            if(isCurrentServerForeign() && Vars.ui != null && Vars.ui.chatfrag != null){
                completeIncomingSlot(slot, "[lightgray]=> " + renderMarkup(translated) + "[]");
            }
        }, error -> {
            Log.warn("ForeignServerTranslator failed to translate received chat: @", error.getMessage());
            completeIncomingSlot(slot, Core.bundle.get("fst.translate.receive.failed", "[scarlet]Failed to translate received chat.[]"));
        });
    }

    private static TranslationSlot reserveIncomingSlot(String speaker, String message){
        if(Vars.ui != null && Vars.ui.chatfrag instanceof TranslatorChatFragment){
            TranslatorChatFragment chat = (TranslatorChatFragment)Vars.ui.chatfrag;
            return chat.reserveTranslationSlot(speaker, message, Core.bundle.get("fst.translate.pending", "=>..."));
        }
        return null;
    }

    private static void completeIncomingSlot(TranslationSlot slot, String message){
        if(Vars.ui != null && Vars.ui.chatfrag instanceof TranslatorChatFragment && slot != null){
            TranslatorChatFragment chat = (TranslatorChatFragment)Vars.ui.chatfrag;
            chat.completeTranslationSlot(slot, message);
        }else if(slot == null && Vars.ui != null && Vars.ui.chatfrag != null){
            Vars.ui.chatfrag.addMessage(message);
        }
    }

    private static Seq<ChatEntry> contextSnapshot(){
        int count = Math.max(0, Core.settings.getInt(contextMessagesKey, 3));
        Seq<ChatEntry> result = new Seq<>();
        int start = Math.max(0, chatHistory.size - count);
        for(int i = start; i < chatHistory.size; i++){
            result.add(chatHistory.get(i));
        }
        return result;
    }

    private static void recordChat(String speaker, String message){
        if(message == null || message.trim().isEmpty()) return;
        chatHistory.add(new ChatEntry(safeSpeaker(speaker), oneLine(message)));
        while(chatHistory.size > maxStoredContext){
            chatHistory.remove(0);
        }
    }

    private static Seq<String> findBundleHints(String currentMessage, Seq<ChatEntry> context){
        Seq<String> sourceTexts = new Seq<>();
        sourceTexts.add(currentMessage);
        for(ChatEntry entry : context){
            sourceTexts.add(entry.message);
        }

        Seq<String> result = new Seq<>();
        ObjectSet<String> seen = new ObjectSet<>();
        if(Core.bundle == null || Core.bundle.getProperties() == null) return result;

        for(ObjectMap.Entry<String, String> entry : Core.bundle.getProperties()){
            String key = entry.key, value = entry.value;
            String candidate = normalizedBundleValue(value);
            if(candidate.length() < 3) continue;

            for(String source : sourceTexts){
                if(normalizeForMatch(source).contains(candidate) && seen.add(key)){
                    result.add(key + " = " + oneLine(Strings.stripColors(value)));
                    break;
                }
            }
        }
        return result;
    }

    private static String normalizedBundleValue(String value){
        String normalized = normalizeForMatch(value);
        int placeholder = normalized.indexOf('{');
        if(placeholder >= 0){
            normalized = normalized.substring(0, placeholder).trim();
        }
        return normalized;
    }

    private static String normalizeForMatch(String value){
        if(value == null) return "";
        return Strings.stripColors(value).replace('\n', ' ').replace('\r', ' ').replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }

    private static String safeSpeaker(String value){
        String speaker = oneLine(Strings.stripColors(value));
        return speaker.isEmpty() ? "Unknown" : speaker;
    }

    private static String oneLine(String value){
        if(value == null) return "";
        return value.replace('\n', ' ').replace('\r', ' ').replaceAll("\\s+", " ").trim();
    }

    private static void alias(String key, String language, String... aliases){
        languageAliases.put(key, language);
        for(String alias : aliases){
            languageAliases.put(alias, language);
        }
    }

    private static LanguageOverride parseLanguageOverride(String body){
        if(body == null || !body.startsWith("'")) return null;

        int end = 1;
        while(end < body.length()){
            char c = body.charAt(end);
            if((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '-'){
                end++;
            }else{
                break;
            }
        }

        if(end <= 1 || end >= body.length()) return null;

        String language = languageAliases.get(body.substring(1, end).toUpperCase(Locale.ROOT));
        if(language == null) return null;

        String text = body.substring(end).trim();
        return text.isEmpty() ? null : new LanguageOverride(body.substring(1, end), language, text);
    }

    private static final class LanguageOverride{
        final String token;
        final String language;
        final String body;

        LanguageOverride(String token, String language, String body){
            this.token = token;
            this.language = language;
            this.body = body;
        }
    }

    public static final class OutgoingMessage{
        public final String prefix;
        public final String body;
        public final String targetLanguage;
        public final boolean translatable;
        public final String overrideToken;

        public OutgoingMessage(String prefix, String body, String targetLanguage, boolean translatable){
            this(prefix, body, targetLanguage, translatable, null);
        }

        public OutgoingMessage(String prefix, String body, String targetLanguage, boolean translatable, String overrideToken){
            this.prefix = prefix;
            this.body = body;
            this.targetLanguage = targetLanguage;
            this.translatable = translatable;
            this.overrideToken = overrideToken;
        }
    }

    public static final class ChatEntry{
        public final String speaker;
        public final String message;

        public ChatEntry(String speaker, String message){
            this.speaker = speaker;
            this.message = message;
        }
    }

    public static final class TranslationContext{
        public final Seq<ChatEntry> messages;
        public final Seq<String> bundleHints;
        public final String outgoingOverrideToken;
        public final String outgoingTargetLanguage;

        public TranslationContext(Seq<ChatEntry> messages, Seq<String> bundleHints){
            this(messages, bundleHints, null, null);
        }

        public TranslationContext(Seq<ChatEntry> messages, Seq<String> bundleHints, String outgoingOverrideToken, String outgoingTargetLanguage){
            this.messages = messages;
            this.bundleHints = bundleHints;
            this.outgoingOverrideToken = outgoingOverrideToken;
            this.outgoingTargetLanguage = outgoingTargetLanguage;
        }

        public TranslationContext withOutgoingOverride(String token, String targetLanguage){
            return new TranslationContext(messages, bundleHints, token, targetLanguage);
        }
    }
}
