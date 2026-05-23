package foreignservertranslator;

import arc.Events;
import arc.util.Log;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.gen.Icon;
import mindustry.mod.Mod;
import mindustry.ui.fragments.TranslatorChatFragment;

public class ForeignServerTranslatorMod extends Mod{
    private boolean installed;

    @Override
    public void init(){
        TranslatorFeature.init();
        TokenStats.init();
        LanguageCatalog.init();
        Events.on(ClientLoadEvent.class, event -> installUi());
        installUi();
    }

    private void installUi(){
        if(installed || Vars.headless || Vars.ui == null || Vars.ui.chatfrag == null || Vars.ui.settings == null) return;

        try{
            TranslatorChatFragment replacement = new TranslatorChatFragment();
            replacement.installOver(Vars.ui.chatfrag);
            Vars.ui.chatfrag = replacement;
            TranslatorFeature.installJoinDialogButtons();
            Vars.ui.settings.addCategory("@fst.settings", Icon.chat, TranslatorSettings::build);
            installed = true;
        }catch(Throwable error){
            Log.err("ForeignServerTranslator failed to install UI hooks.", error);
        }
    }
}
