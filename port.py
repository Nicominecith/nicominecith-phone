"""Passt den 26.4-Code an eine Minecraft-Version an. Aufruf in GitHub: python port.py 1.21.11"""
import json, pathlib, re, sys, urllib.request

mc = sys.argv[1]
v = tuple(int(x) for x in mc.split('.'))
old = v < (26,)

def fabric_api():
    if len(sys.argv) > 2: return sys.argv[2]
    url = 'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml'
    xml = urllib.request.urlopen(url, timeout=60).read().decode()
    found = [x for x in re.findall(r'<version>([^<]+)</version>', xml) if x.endswith('+' + mc)]
    if not found: sys.exit('Keine Fabric API fuer ' + mc)
    return found[-1]

def mcef_modern():
    versions = {
        '1.21.10': '0.3.3+mc1.21.10.jcef146.0.10',
        '1.21.11': '0.3.3+mc1.21.11.jcef146.0.10',
        '26.1.2': '0.3.3+mc26.1.jcef146.0.10',
        '26.2': '0.3.3+mc26.2.jcef146.0.10',
        '26.3': '0.3.4+mc26.3.jcef146.0.10',
        '26.4': '0.3.4+mc26.4.jcef146.0.10',
    }
    if mc not in versions: sys.exit('Keine passende MCEF-Version fuer ' + mc)
    return versions[mc]

for f in pathlib.Path('src/main/java').rglob('*.java'):
    s = f.read_text(encoding='utf-8')
    if v < (26, 4):
        s = s.replace('HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nicophone", "twitch_panel"), TwitchOverlay::render);',
                      'HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nicophone", "twitch_panel"), (graphics, deltaTracker) -> render(graphics));')
        g = 'GuiGraphics' if old else 'GuiGraphicsExtractor'
        name = 'render' if old else 'extractRenderState'
        s = re.sub(r'public void extractRenderState\(GuiGraphicsExtractor (\w+)\)',
                   rf'public void {name}({g} \1, int mouseX, int mouseY, float delta)', s)
        s = re.sub(r'super\.extractRenderState\((\w+)\)', rf'super.{name}(\1, mouseX, mouseY, delta)', s)
    if v < (26, 4):
        s = s.replace('forUI(Holder.direct(event),', 'forUI(event,')
    if v < (26, 3):
        s = s.replace('com.mojang.blaze3d.Blaze3D', 'net.minecraft.util.Util').replace('Blaze3D.openUri(', 'Util.getPlatform().openUri(')
    if v < (26, 4):
        s = s.replace('UI_BUTTON_CLICK, pitch', 'UI_BUTTON_CLICK.value(), pitch')
        s = s.replace('net.minecraft.client.gui.GuiPipeline', 'net.minecraft.client.renderer.RenderPipelines')
        s = s.replace('GuiPipeline.TEXTURED', 'RenderPipelines.GUI_TEXTURED')
    if v < (26, 2):
        s = s.replace('.gui.setScreen(', '.setScreen(')
        s = s.replace('.gui.hud.isHidden()', '.options.hideGui')
    if f.name == 'TwitchBrowserScreen.java':
        if v < (26, 4):
            s = s.replace('net.minecraft.client.gui.GuiPipeline', 'net.minecraft.client.renderer.RenderPipelines')
            s = s.replace('GuiPipeline.TEXTURED', 'RenderPipelines.GUI_TEXTURED')
        # 26.x uses the renderer.state.gui package. The 1.21.x branch
        # places this render state under gui.render.state instead.
        if old:
            s = s.replace('net.minecraft.client.renderer.state.gui.BlitRenderState',
                          'net.minecraft.client.gui.render.state.BlitRenderState')
            s = s.replace('guiRenderState.addGuiElement(', 'guiRenderState.submitGuiElement(')
        if v < (26, 3):
            s = s.replace('com.mojang.renderpearl.api.textures.FilterMode', 'com.mojang.blaze3d.textures.FilterMode')
            s = s.replace('com.mojang.renderpearl.api.textures.GpuTextureView', 'com.mojang.blaze3d.textures.GpuTextureView')
        # 1.21.10's TextureSetup takes only the view; the sampler overload
        # and RenderSystem sampler cache are present in 1.21.11 and later.
        if mc == '1.21.10':
            s = re.sub(r'TextureSetup\.singleTexture\(textureView,\s*RenderSystem\.getSamplerCache\(\)\.getClampToEdge\(FilterMode\.LINEAR\)\)',
                       'TextureSetup.singleTexture(textureView)', s)
            s = re.sub(r'^import com\.mojang\.blaze3d\.systems\.RenderSystem;\s*$', '', s, flags=re.MULTILINE)
            s = re.sub(r'^import com\.mojang\.blaze3d\.textures\.FilterMode;\s*$', '', s, flags=re.MULTILINE)
    if f.name == 'PhoneScreen.java' and v < (26, 2):
        s = s.replace('Screenshot.grab(minecraft, false);',
                      'Screenshot.grab(FabricLoader.getInstance().getGameDir().toFile(), minecraft.getMainRenderTarget(), screenshot -> { });')
    if old:
        s = s.replace('GuiGraphicsExtractor', 'GuiGraphics').replace('.centeredText(', '.drawCenteredString(')
        s = re.sub(r'\bg\.text\(', 'g.drawString(', s)
        s = s.replace('graphics.text(', 'graphics.drawString(')
        s = s.replace('keymapping.v1.KeyMappingHelper', 'keybinding.v1.KeyBindingHelper')
        s = s.replace('KeyMappingHelper.registerKeyMapping', 'KeyBindingHelper.registerKeyBinding')
        s = s.replace('net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry',
                      'net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback')
        s = re.sub(r'HudElementRegistry\.addLast\(Identifier\.fromNamespaceAndPath\("nicophone", "twitch_panel"\),\s*\(graphics, deltaTracker\) -> render\(graphics\)\);',
                   'HudRenderCallback.EVENT.register((graphics, tickCounter) -> render(graphics));', s)
    if v < (1, 21, 11):
        s = s.replace('net.minecraft.resources.Identifier', 'net.minecraft.resources.ResourceLocation')
        s = s.replace('Identifier.fromNamespaceAndPath', 'ResourceLocation.fromNamespaceAndPath')
        s = s.replace('net.minecraft.util.Util', 'net.minecraft.Util')
    f.write_text(s, encoding='utf-8')

plugin = 'net.fabricmc.fabric-loom-remap' if old else 'net.fabricmc.fabric-loom'
dep = 'modImplementation' if old else 'implementation'
mappings = 'mappings loom.officialMojangMappings()' if old else ''
java = 21 if old else 25
pathlib.Path('build.gradle').write_text(f"""plugins {{ id '{plugin}' version '1.19.7' }}
repositories {{ maven {{ url = 'https://maven.dimaskama.net/releases' }}; mavenCentral() }}
version = '1.17.0+{mc}'
dependencies {{
    implementation 'javazoom:jlayer:1.0.1'
    include 'javazoom:jlayer:1.0.1'
    minecraft 'com.mojang:minecraft:{mc}'
    {mappings}
    {dep} 'net.fabricmc:fabric-loader:0.20.1'
    {dep} 'net.fabricmc.fabric-api:fabric-api:{fabric_api()}'
    {dep} 'net.dimaskama:mcef-modern:{mcef_modern()}'
}}
tasks.withType(JavaCompile).configureEach {{ options.release = {java}; options.encoding = 'UTF-8' }}
def buildNr = System.getenv('GITHUB_RUN_NUMBER') ?: '0'
processResources {{ inputs.property 'version', version; inputs.property 'build', buildNr; filesMatching('fabric.mod.json') {{ expand 'version': version, 'build': buildNr }} }}
""", encoding='utf-8')
m = pathlib.Path('src/main/resources/fabric.mod.json')
d = json.loads(m.read_text(encoding='utf-8'))
d['depends'].update(minecraft=mc if old else '~' + '.'.join(mc.split('.')[:2]), java=f'>={java}')
m.write_text(json.dumps(d, indent=2, ensure_ascii=False), encoding='utf-8')
