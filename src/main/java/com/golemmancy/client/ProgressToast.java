package com.golemmancy.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.progress.ProgressMilestones;
import com.golemmancy.research.ResearchLocks;
import com.golemmancy.research.ResearchNodes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/**
 * Aviso no canto da tela quando um objetivo da aba Progresso se completa: o objetivo feito e o próximo passo
 * (ou a pesquisa que falta para ele). Decidido em 31/12/2026: "Livro + aviso na tela".
 */
public class ProgressToast implements Toast {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("toast/advancement");
    private static final long SHOW_MS = 6000L;

    private final ProgressMilestones.Milestone done;
    @Nullable private final Component next;

    /** Primeira lista depois de entrar no mundo: só guarda, sem aviso (o que já estava feito não é novidade). */
    private static boolean primed;
    private static Set<String> known = Set.of();

    public ProgressToast(ProgressMilestones.Milestone done, @Nullable Component next) {
        this.done = done;
        this.next = next;
    }

    /** Chamado a cada lista nova vinda do servidor. */
    public static void onSync(List<String> ids) {
        Set<String> now = Set.copyOf(ids);
        if (primed) {
            Set<String> added = new HashSet<>(now);
            added.removeAll(known);
            for (String id : added) {
                ProgressMilestones.Milestone m = ProgressMilestones.byId(id);
                if (m != null) Minecraft.getInstance().getToasts().addToast(new ProgressToast(m, nextStep(now)));
            }
        }
        known = now;
        primed = true;
    }

    /** Ao sair do mundo: o próximo mundo começa sem avisos atrasados. */
    public static void reset() {
        primed = false;
        known = Set.of();
    }

    /** O próximo objetivo disponível; se a pesquisa dele faltar, diz qual pesquisar. */
    @Nullable
    private static Component nextStep(Set<String> done) {
        for (ProgressMilestones.Milestone m : ProgressMilestones.all()) {
            if (done.contains(m.id()) || !m.isAvailable(done)) continue;
            String research = ResearchLocks.forTrigger(m.trigger());
            if (research != null && !com.golemmancy.research.ResearchSavedData.getClientCompleted().contains(research)) {
                ResearchNodes.Node node = ResearchNodes.byId(research);
                return Component.translatable("golemmancy.toast.progress.next_research",
                        node != null ? node.title() : Component.literal(research), m.title());
            }
            return Component.translatable("golemmancy.toast.progress.next", m.title());
        }
        return null;
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long time) {
        graphics.blitSprite(BACKGROUND, 0, 0, width(), height());
        graphics.renderFakeItem(done.iconStack(), 8, 8);
        var font = toasts.getMinecraft().font;
        List<FormattedCharSequence> title = font.split(Component.translatable("golemmancy.toast.progress.title", done.title()), 125);
        if (!title.isEmpty()) graphics.drawString(font, title.getFirst(), 30, 7, 0xFFE6C78A, false);
        if (next != null) {
            List<FormattedCharSequence> lines = font.split(next, 125);
            if (!lines.isEmpty()) graphics.drawString(font, lines.getFirst(), 30, 18, 0xFFFFFFFF, false);
        }
        return time >= SHOW_MS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
