package lastai.sagalib.bridge.magiclib;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.ModSpecAPI;
import lastai.sagalib.core.BountyAccept;
import lastai.sagalib.core.Bounties;
import lastai.sagalib.game.BountyBridge;
import org.magiclib.bounty.ActiveBounty;
import org.magiclib.bounty.MagicBountyCoordinator;
import org.magiclib.bounty.MagicBountyLoader;
import org.magiclib.bounty.MagicBountySpec;
import org.magiclib.util.MagicTxt;

/**
 * SagaLib's MagicLib bridge (task #59), checked against MagicLib 1.5.6 and 1.6.1 (Saga Forge FORMATS.md,
 * "MagicLib 1.5.6 bounties"; task #88 for 1.5.8+). Compiled against MagicLib's jar by build.sh and loaded by name only
 * when MagicLib is enabled (game/MagicBounties). Accepting does what MagicLib's own board and its
 * old bar event do: createActiveBounty (the place is picked and the fleet spawned) if the board
 * hasn't yet, then acceptBounty with the reputation and the paying faction (and, before MagicLib 1.5.8, the
 * scaled credit reward: core/BountyAccept).
 */
public class MagicLibBridge implements BountyBridge {
    private static MagicBountySpec spec(String id) {
        MagicBountySpec s = MagicBountyLoader.getBountyData(id);
        if (s != null) return s;
        ActiveBounty a = MagicBountyCoordinator.getInstance().getActiveBounty(id);
        return a == null ? null : a.getSpec();
    }

    @Override
    public boolean known(String id) { return spec(id) != null; }

    @Override
    public String memKey(String id) {
        MagicBountySpec s = spec(id);
        return s == null || s.job_memKey == null || s.job_memKey.trim().isEmpty() ? null : s.job_memKey;
    }

    @Override
    public String accept(String id, InteractionDialogAPI dialog) {
        final MagicBountyCoordinator c = MagicBountyCoordinator.getInstance();
        if (c.getCompletedBounties().contains(id)) return "MagicLib lists it as finished";
        ActiveBounty a = c.getActiveBounty(id);
        if (a != null && a.getStage() != ActiveBounty.Stage.NotAccepted) return "MagicLib has it as " + a.getStage().name();
        MagicBountySpec s = spec(id);
        if (s == null) return "MagicLib has no bounty \"" + id + "\"";
        if (a == null) {
            a = c.createActiveBounty(id, s);
            if (a == null) return "MagicLib couldn't create it (no place for the fleet found, or no fleet; see MagicLib's lines in starsector.log)";
        }
        SectorEntityToken from = dialog != null && dialog.getInteractionTarget() != null ? dialog.getInteractionTarget() : Global.getSector().getPlayerFleet();
        // MagicLib 1.5.8 dropped acceptBounty's credit argument (task #88): BountyAccept calls the form this
        // MagicLib has, and with 1.5.8 or later (by its mod_info version) only the new one.
        ModSpecAPI ml = Global.getSettings().getModManager().getModSpec(Bounties.MAGICLIB);
        final ActiveBounty bounty = a;
        String why = BountyAccept.accept(bounty, SectorEntityToken.class, ml == null ? null : ml.getVersion(), from, new BountyAccept.Credits() {
            public Float get() { return bounty.calculateCreditReward(c.getPreScalingCreditRewardMultiplier(), c.getPostScalingCreditRewardMultiplier()); }
        }, s.job_reputation_reward, s.job_forFaction);
        if (why != null) return why;
        if (dialog != null && dialog.getTextPanel() != null) {
            // MagicLib's own line ("Accepted job: "), as its bar event shows it
            dialog.getTextPanel().addPara("%s", Misc.getHighlightColor(), MagicTxt.getString("mb_accepted") + s.job_name);
        }
        return null;
    }
}
