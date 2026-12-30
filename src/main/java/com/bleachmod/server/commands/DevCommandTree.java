package com.bleachmod.server.commands;

import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.FormRegistry;
import com.bleachmod.common.network.SyncHelper;
import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.builder.*;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.*;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.*;

/** Small canonical command surface; legacy commands forward to the same services. */
public final class DevCommandTree {
    private DevCommandTree() { }
    @FunctionalInterface private interface Action { void apply(CommandContext<CommandSourceStack> ctx, ServerPlayer player, PlayerData data) throws CommandSyntaxException; }

    public static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.executes(DevCommandTree::help);
        root.then(literal("help").executes(DevCommandTree::help)
                .then(literal("kits").executes(ctx -> helpPage(ctx,"kits")))
                .then(literal("cheats").executes(ctx -> helpPage(ctx,"cheats")))
                .then(literal("progress").executes(ctx -> helpPage(ctx,"progress")))
                .then(literal("orders").executes(ctx -> helpPage(ctx,"orders")))
                .then(literal("legacy").executes(ctx -> helpPage(ctx,"legacy"))));
        root.then(targets(literal("status"), (ctx, p, d) -> { }));
        root.then(literal("kit").executes(DevCommandTree::help)
                .then(literal("shinigami").executes(DevCommandTree::help)
                    .then(identityNode()))
                .then(targets(literal("quincy"), (ctx, p, d) -> DevKitService.quincy(p, d))));
        root.then(literal("cheats").executes(DevCommandTree::help)
                .then(targets(literal("all"), (ctx, p, d) -> DevKitService.cheatsAll(p, d)))
                .then(targets(literal("off"), (ctx, p, d) -> DevKitService.cheatsOff(p, d)))
                .then(toggle("cooldowns", DevKitService::setCooldownCheat))
                .then(toggle("reiatsu", DevKitService::setReiatsuCheat)));
        root.then(literal("progress").executes(DevCommandTree::help)
                .then(targets(literal("vollstandig"),(ctx,p,d)->{
                    if(!com.bleachmod.common.quincy.QuincyTechniqueService.isQuincy(d))throw new IllegalArgumentException("Selecione kit Quincy primeiro.");
                    d.getQuincy().grantVollstandig();
                }))
                .then(targets(literal("shunpo"),(ctx,p,d)->{
                    if(!"shinigami".equals(d.getCharacter().getRace()))throw new IllegalArgumentException("Shunpo exige kit Shinigami.");
                    d.getSkills().registerOrUpdate("shunpo",1);
                    d.getSkills().get("shunpo").setLevel(1);
                    if(d.getCharacter().getMastery("hoho","shunpo")<=0.0D) d.getCharacter().setMastery("hoho","shunpo",0.0D);
                }))
                .then(targets(literal("max"), (ctx, p, d) -> DevKitService.maximize(d)))
                .then(literal("points").then(targets(argument("amount", IntegerArgumentType.integer(1, 1_000_000)),
                    (ctx, p, d) -> d.getResources().addTrainingPoints(IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(literal("mastery").then(argument("form", StringArgumentType.word())
                    .suggests((ctx, b) -> SharedSuggestionProvider.suggest(java.util.List.of("sealed", "shikai", "bankai"), b))
                    .then(targets(argument("value", DoubleArgumentType.doubleArg(0, 100)), (ctx, p, d) -> {
                        if (!"shinigami".equals(d.getCharacter().getRace())) throw new IllegalArgumentException("Este ajuste de forma exige kit Shinigami; Quincy não possui Shikai/Bankai.");
                        String form = StringArgumentType.getString(ctx, "form");
                        var def = FormRegistry.getForm("shinigami", "zanpakuto", form);
                        if (def == null || DoubleArgumentType.getDouble(ctx, "value") > def.getMaxMastery()) throw new IllegalArgumentException("Forma ou maestria inválida para a configuração atual.");
                        d.getCharacter().setMastery("zanpakuto", form, DoubleArgumentType.getDouble(ctx, "value"));
                        for (int slot = 1; slot <= 4; slot++) if (com.bleachmod.common.technique.TechniqueProgression.available(d.getCharacter(), form, slot)) d.getCharacter().unlockTechnique(form, slot);
                    })))));
        root.then(literal("era").executes(DevCommandTree::help).then(literal("set").then(targets(argument("era", IntegerArgumentType.integer(1, 1000)),
                (ctx, p, d) -> d.getCharacter().setPersonalEra(IntegerArgumentType.getInteger(ctx, "era"))))));
        // Phase 1.4 g QA: quest completion through the service (so its hooks fire) and the first Zanpakuto choice.
        root.then(literal("quest").executes(DevCommandTree::help).then(literal("complete")
                .then(targets(argument("key", StringArgumentType.string()), (ctx, p, d) -> completeQuest(p, d, StringArgumentType.getString(ctx, "key"))))));
        root.then(literal("zanpakuto").executes(DevCommandTree::help)
                .then(literal("choose").then(targets(argument("identity", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(com.bleachmod.common.technique.FirstZanpakutoChoice.OPTIONS.stream().map(o -> o.identity()).toList(), b)),
                    (ctx, p, d) -> {
                        var result = com.bleachmod.common.technique.FirstZanpakutoChoice.choose(p, d, StringArgumentType.getString(ctx, "identity"));
                        if (result != com.bleachmod.common.technique.FirstZanpakutoChoice.Result.OK) throw new IllegalArgumentException("Escolha recusada: " + result);
                    })))
                .then(targets(literal("open"), (ctx, p, d) -> {
                    if (!com.bleachmod.common.technique.FirstZanpakutoChoice.openInnerWorld(p)) throw new IllegalArgumentException("Mundo Interior fechado: exige PREP-01 concluída e escolha pendente.");
                }))
                .then(literal("choice").then(targets(literal("reset"), (ctx, p, d) -> {
                    d.getCharacter().setFirstZanpakutoChosen(false);
                    d.getCharacter().setInnerWorldAwakened(false); // The Jinzen focus test is required again.
                }))));
        // Denreishinki QA: orders and the Hollow lure.
        root.then(literal("order").executes(DevCommandTree::help)
                .then(literal("offer").then(targets(orderType(), (ctx, p, d) -> devOrder(p, ctx, false))))
                .then(literal("here").then(targets(orderType(), (ctx, p, d) -> devOrder(p, ctx, true))))
                .then(targets(literal("clear"), (ctx, p, d) -> com.bleachmod.common.order.OrderService.clear(p))));
        root.then(literal("lure").executes(DevCommandTree::help)
                .then(targets(literal("start"), (ctx, p, d) -> {
                    if (!com.bleachmod.common.order.LureService.start(p)) throw new IllegalArgumentException("A isca não pôde começar (desligada, bloqueada, Pacífico ou já ativa).");
                }))
                .then(targets(literal("menos"), (ctx, p, d) -> {
                    if (!com.bleachmod.common.order.LureService.isActive(p)) throw new IllegalArgumentException("Nenhuma isca ativa.");
                    com.bleachmod.common.order.LureService.forceMenos(p);
                })));
        SpiritCommands.attach(root);
        // B4: the Inner World base. "enter" skips the sword and the questline switch, never the safety checks.
        root.then(literal("innerworld").executes(DevCommandTree::help)
                .then(literal("enter").then(targets(argument("identity", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(com.bleachmod.common.technique.ShikaiTrial.WITH_QUESTLINE, b)),
                    (ctx, p, d) -> enterInnerWorld(p, d, StringArgumentType.getString(ctx, "identity"))))
                    .then(targets(literal("bound"), (ctx, p, d) -> enterInnerWorld(p, d, d.getCharacter().getZanpakutoIdentity()))))
                .then(targets(literal("leave"), (ctx, p, d) -> {
                    if (com.bleachmod.server.world.InnerWorldService.leave(p, d) == com.bleachmod.server.world.InnerWorldService.Way.NONE)
                        throw new IllegalArgumentException("Nenhuma estadia no Mundo Interior para encerrar.");
                }))
                .then(literal("questline") // Server side only; see ShikaiTrial for the client of a dedicated server.
                        .then(literal("on").executes(ctx -> questline(ctx, true)))
                        .then(literal("off").executes(ctx -> questline(ctx, false))))
                .then(literal("info").executes(ctx -> innerWorldInfo(ctx, ctx.getSource().getPlayerOrException()))
                        .then(argument("targets", EntityArgument.player())
                                .executes(ctx -> innerWorldInfo(ctx, EntityArgument.getPlayer(ctx, "targets"))))));
        // The two scenes of the inner world of Senbonzakura, without its quest.
        root.then(literal("innerworld").then(literal("scene").executes(DevCommandTree::help)
                .then(targets(literal("arrival"), (ctx, p, d) -> {
                    if (d.getInnerWorld().inside() && com.bleachmod.server.world.InnerWorldService.leave(p, d) == com.bleachmod.server.world.InnerWorldService.Way.NONE)
                        throw new IllegalArgumentException("A estadia atual não pôde ser encerrada.");
                    com.bleachmod.server.world.MirrorWorldPlaces.visit(p);
                }))
                .then(targets(literal("name"), (ctx, p, d) -> {
                    if (!com.bleachmod.server.world.MirrorWorldPlaces.name(p)) throw new IllegalArgumentException("Só dentro do Mundo Interior da Senbonzakura e uma vez por visita: use antes 'scene arrival' ou 'scene trees'.");
                }))
                .then(targets(literal("trees"), (ctx, p, d) -> {
                    if (!com.bleachmod.server.world.MirrorWorldPlaces.again(p)) throw new IllegalArgumentException("Só dentro do Mundo Interior da Senbonzakura.");
                }))));
        MirrorCommands.attach(root);
        SewnCommands.attach(root);
        root.then(literal("reset").executes(DevCommandTree::help)
                .then(targets(literal("combat"), (ctx, p, d) -> DevKitService.resetCombat(p, d, true))));
    }

    private static int questline(CommandContext<CommandSourceStack> ctx, boolean on) {
        com.bleachmod.common.technique.ShikaiTrial.useForTest(on ? com.bleachmod.common.technique.ShikaiTrial.WITH_QUESTLINE : null);
        ctx.getSource().sendSuccess(() -> Component.literal("Questline das Zanpakutōs: " + (on ? "ligada (só neste servidor, até reiniciar)." : "padrão.")), true);
        return 1;
    }

    private static void enterInnerWorld(ServerPlayer player, PlayerData data, String identity) {
        var block = com.bleachmod.server.world.InnerWorldService.enter(player, data, identity);
        if (block == com.bleachmod.server.world.InnerWorldService.Block.RELEASED
                || block == com.bleachmod.server.world.InnerWorldService.Block.BUSY) // The same words the Jinzen uses.
            player.displayClientMessage(Component.translatable("message.bleachmod.jinzen."
                    + (block == com.bleachmod.server.world.InnerWorldService.Block.BUSY ? "technique" : "released")), false);
        if (block != com.bleachmod.server.world.InnerWorldService.Block.OK) throw new IllegalArgumentException("Entrada recusada: " + block);
    }

    private static int innerWorldInfo(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null) return 0;
        var session = data.getInnerWorld().session();
        int slot = com.bleachmod.server.world.InnerWorldSlots.get(player.server).slot(player.getUUID());
        var center = com.bleachmod.server.world.InnerWorldSlots.center(slot);
        var origin = session.getCompound("origin");
        var visit = data.getInnerWorld().inside() ? com.bleachmod.server.world.InnerWorldService.visitCenter(session) : center;
        String text = player.getGameProfile().getName() + ": lugar " + slot + " (" + center.getX() + ", " + center.getZ() + "), "
                + (visit.equals(center) ? "" : "nesta visita em (" + visit.getX() + ", " + visit.getZ() + "), ")
                + (data.getInnerWorld().inside() ? "dentro de " + session.getString("world") + "; origem " + origin.getString("dimension")
                        + String.format(java.util.Locale.ROOT, " %.2f %.2f %.2f", origin.getDouble("x"), origin.getDouble("y"), origin.getDouble("z"))
                        : "fora")
                + "; itens retidos " + data.getInnerWorld().held().size() + ".";
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    /** Order types, plus the rare enemies by name. */
    private static RequiredArgumentBuilder<CommandSourceStack, String> orderType() {
        return argument("type", StringArgumentType.word()).suggests((ctx, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(
                java.util.Arrays.stream(com.bleachmod.common.order.OrderType.values()).map(t -> t.id()),
                com.bleachmod.common.order.OrderTemplateRegistry.all().stream().map(t -> t.foe()).filter(java.util.Objects::nonNull).distinct()), b));
    }

    /** {@code here} places the order about 12 blocks ahead and accepts it, so it stages at once. */
    private static void devOrder(ServerPlayer player, CommandContext<CommandSourceStack> ctx, boolean here) {
        String name = StringArgumentType.getString(ctx, "type");
        var type = com.bleachmod.common.order.OrderType.fromId(name);
        var rare = com.bleachmod.common.order.OrderTemplateRegistry.all().stream().filter(t -> name.equals(t.foe())).findFirst().orElse(null);
        if (type == null && rare == null) throw new IllegalArgumentException("Tipo de ordem desconhecido.");
        java.util.function.Supplier<net.minecraft.core.BlockPos> site = !here
                ? () -> com.bleachmod.common.order.OrderSitePicker.pick(player, player.getRandom())
                : () -> {
                    var ahead = player.blockPosition().relative(player.getDirection(), 12);
                    var ground = com.bleachmod.common.order.OrderSitePicker.surface(player.serverLevel(), ahead);
                    return ground != null && Math.abs(ground.getY() - ahead.getY()) <= 8 ? ground : ahead;
                };
        long now = player.level().getGameTime();
        var order = rare != null ? com.bleachmod.common.order.OrderService.offerTemplate(player, rare, now, site)
                : com.bleachmod.common.order.OrderService.offer(player, type, now, site);
        if (order == null) throw new IllegalArgumentException("Nenhuma ordem ofertada: exige Denreishinki (M1), Overworld, menos de "
                + com.bleachmod.common.order.OrderService.MAX_OFFERED + " ofertas pendentes, um modelo permitido e um local válido.");
        if (here) com.bleachmod.common.order.OrderService.accept(player, order);
    }

    private static void completeQuest(ServerPlayer player, PlayerData data, String key) {
        var quest = com.bleachmod.common.quest.QuestRegistry.getQuest(key);
        if (quest == null) throw new IllegalArgumentException("Missão desconhecida: " + key);
        var quests = data.getPlayerQuestData();
        if (quests.isCompleted(key)) throw new IllegalArgumentException("Missão já concluída: " + key);
        if (!quests.isAccepted(key)) quests.acceptQuest(key, quest);
        var progress = quests.getProgress(key);
        progress.setEncounterStarted(true);
        for (int i = 0; i < quest.getObjectives().size(); i++)
            progress.setObjectiveProgress(i, progress.getRequired(i, quest.getObjectives().get(i).getRequired()));
        com.bleachmod.common.quest.QuestService.checkAndComplete(player, data, key, quest);
        if (!quests.isCompleted(key)) throw new IllegalArgumentException("A missão não pôde ser concluída: " + key);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> identityNode() {
        return targets(argument("identity", StringArgumentType.word())
                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(DevKitService.IDENTITIES, b)),
                (ctx, p, d) -> DevKitService.shinigami(p, d, StringArgumentType.getString(ctx, "identity")));
    }

    @FunctionalInterface private interface Toggle { void apply(ServerPlayer p, PlayerData d, boolean on); }
    private static LiteralArgumentBuilder<CommandSourceStack> toggle(String name, Toggle action) {
        return literal(name).executes(DevCommandTree::help)
                .then(targets(literal("on"), (ctx, p, d) -> action.apply(p, d, true)))
                .then(targets(literal("off"), (ctx, p, d) -> action.apply(p, d, false)));
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T targets(T builder, Action action) {
        builder.executes(ctx -> run(ctx, false, action));
        builder.then(argument("player", EntityArgument.player()).executes(ctx -> run(ctx, true, action)));
        return builder;
    }

    private static int run(CommandContext<CommandSourceStack> ctx, boolean explicit, Action action) throws CommandSyntaxException {
        // root requires permission 2; recheck for direct programmatic invocation.
        if (!ctx.getSource().hasPermission(2)) throw error("É necessário ser operador para usar /bleachdev.");
        var player = explicit ? EntityArgument.getPlayer(ctx, "player") : ctx.getSource().getPlayerOrException();
        var data = SyncHelper.require(player);
        try {
            boolean readOnly = ctx.getNodes().stream().anyMatch(n -> n.getNode().getName().equals("status"));
            if (!readOnly) DevKitService.requireCharacter(data);
            action.apply(ctx, player, data);
            if (!readOnly) DevKitService.finish(player, data);
        } catch (IllegalArgumentException ex) { throw error(ex.getMessage()); }
        boolean diagnostic = ctx.getNodes().stream().anyMatch(n -> n.getNode().getName().equals("status"));
        ctx.getSource().sendSuccess(() -> Component.literal(diagnostic ? status(player,data) : summary(data)), false);
        if (ctx.getNodes().stream().anyMatch(n -> n.getNode().getName().equals("all")))
            ctx.getSource().sendSuccess(() -> Component.literal("Preset all: maestria máxima do kit e mínimo de 10000 pontos. Stamina normal. Progressão fica salva; cheats off restaura custos. Detalhes: /bleachdev help cheats"), false);
        return 1;
    }

    private static CommandSyntaxException error(String text) { return new SimpleCommandExceptionType(Component.literal(text)).create(); }

    public static String status(ServerPlayer player, PlayerData data) {
        var c = data.getCharacter();
        boolean shinigami = "shinigami".equals(c.getRace());
        return player.getScoreboardName() + " | raça=" + c.getRace()
                + (shinigami ? " | kit=" + c.getZanpakutoIdentity() + " | forma=" + c.getActiveForm() + " -> " + c.getSelectedForm() : " | kit=Quincy (identidade zanpakutō arquivada=" + c.getZanpakutoIdentity() + ")")
                + " | Reiatsu=" + data.getResources().getCurrentReiatsu() + "/" + data.getResources().getMaxReiatsu()
                + " | cheats: cooldowns=" + (data.getStatus().areCooldownsDisabled() ? "on (sem espera)" : "off")
                + ", reiatsu=" + (data.getResources().areCostsDisabled() ? "on (sem custo)" : "off")
                + " | all=" + DevKitService.allEnabled(player) + " | pontos=" + data.getResources().getTrainingPoints()
                + (shinigami ? " | maestria selada/Shikai/Bankai=" + c.getMastery("zanpakuto", "sealed") + "/" + c.getMastery("zanpakuto", "shikai") + "/" + c.getMastery("zanpakuto", "bankai") : " | domínio Quincy="+data.getQuincy().getMastery()+"/100");
    }

    private static String summary(PlayerData data) {
        String kit="shinigami".equals(data.getCharacter().getRace())?data.getCharacter().getZanpakutoIdentity():data.getCharacter().getRace();
        return "Kit: "+kit+" | cheats CD: "+(data.getStatus().areCooldownsDisabled()?"on":"off")
                +" | Reiatsu: "+(data.getResources().areCostsDisabled()?"livre":"normal")+" | pontos: "+Math.round(data.getResources().getTrainingPoints());
    }

    public static int help(CommandContext<CommandSourceStack> ctx) { return helpPage(ctx,"main"); }
    private static int helpPage(CommandContext<CommandSourceStack> ctx,String page) {
        String text=switch(page) {
            case "kits" -> "Kits — alvo opcional ao final; padrão: você.\n"
                    +"/bleachdev kit shinigami <zanpakuto> [jogador]\n"
                    +"/bleachdev kit quincy [jogador]\n"
                    +"Troca segura, preservando itens e progresso.\n"
                    +"Shinigami: selada, próxima Bankai; Asauchi sem Bankai.\n"
                    +"Zanpakutō: "+String.join(", ",DevKitService.IDENTITIES);
            case "cheats" -> "Cheats — on ATIVA a ausência de custo/espera.\n"
                    +"/bleachdev cheats all|off [jogador]\n"
                    +"/bleachdev cheats cooldowns|reiatsu on|off [jogador]\n"
                    +"all: Reiatsu cheio, maestrias do kit máximas, mínimo 10000 pontos.\n"
                    +"Stamina normal. off não desfaz progresso concedido.\n"
                    +"Overrides terminam ao sair/morrer. Domínio e técnicas Quincy têm maestrias próprias; aquisição narrativa ainda é protótipo.";
            case "orders" -> "Denreishinki — alvo opcional ao final; padrão: você.\n"
                    +"/bleachdev order offer <tipo> [jogador] — oferta em local normal\n"
                    +"/bleachdev order here <tipo> [jogador] — oferta ativa a ~12 blocos\n"
                    +"/bleachdev order clear [jogador]\n"
                    +"/bleachdev lure start|menos [jogador]\n"
                    +"Tipos: purification, plus_rescue, pack, fleeing, resolved";
            case "progress" -> "Progressão administrativa — alterações ficam salvas.\n"
                    +"/bleachdev progress vollstandig [jogador] — concessão provisória Quincy; G ativar, V retornar\n/bleachdev progress max [jogador]\n"
                    +"/bleachdev progress points <quantidade> [jogador] — adicionar\n"
                    +"/bleachdev progress mastery <sealed|shikai|bankai> <valor> [jogador]\n"
                    +"max não liga cheats. Maestria segue limite configurado.\n"
                    +"/bleachdev quest complete \"<chave>\" [jogador] — conclui pelo serviço (ex.: \"shinigami_substitute:9\")\n"
                    +"/bleachdev zanpakuto choose <id> [jogador] — escolha da primeira Zanpakutō, com as regras do servidor\n"
                    +"/bleachdev zanpakuto open [jogador] — abre a tela do Mundo Interior (mesmo ponto de entrada do K)\n"
                    +"/bleachdev zanpakuto choice reset [jogador] — só zera a marca de escolha; NÃO apaga compras nem Maestria e NÃO desfaz o vínculo";
            case "legacy" -> "Atalhos antigos temporariamente compatíveis.\n"
                    +"bankai/quincy/zanpakuto bind: prefira kit.\n"
                    +"reiatsu/cooldowns: prefira cheats; clear: reset combat.\n"
                    +"points/mastery/skill: ajustes de progressão antigos.\n"
                    +"inspect: status. asauchi give: kit shinigami asauchi.\n"
                    +"appearance e assets continuam ferramentas especializadas.";
            default -> "Bleach — laboratório. Alvo opcional ao final; padrão: você.\n"
                    +"/bleachdev kit shinigami <id> | kit quincy\n"
                    +"/bleachdev cheats all | cheats off\n"
                    +"/bleachdev status | reset combat\n"
                    +"/bleachdev progress max | progress points <quantidade>\n"
                    +"/bleachdev order offer|here <tipo> | order clear | lure start|menos\n"
                    +"/bleachdev spirit summon <espírito> [pose] | spirit pose <pose> | spirit clear\n"
                    +"/bleachdev mirror open [plain] | mirror clear\n"
                    +"Detalhes: /bleachdev help kits|cheats|progress|orders|legacy";
        };
        ctx.getSource().sendSuccess(() -> Component.literal(text),false);
        return 1;
    }
}
