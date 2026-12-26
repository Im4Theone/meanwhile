"""gen.py OUTPUT [--test] [versions...]: writes one complete project per Minecraft version. The folder's name picks the loader."""
import os,re,sys,shutil,json
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from pp import *;from versions import *
HERE=os.path.dirname(os.path.abspath(__file__));M=HERE+'/master'
def java(v): n=num(v);return 25 if n>=260000 else 21 if n>=12005 else 17 if n>=11800 else 16 if n>=11700 else 8
def w(p,t):
    os.makedirs(os.path.dirname(p),exist_ok=True);open(p,'w').write(t)
def oldnames(t):
    """Forge for 1.16.5 still uses its own names for Minecraft's classes. Swaps them in, leaving strings and comments alone."""
    names=json.load(open(HERE+'/forge-1.16.5-names.json'));full={};short={};inner={}
    for a,b in names.items():
        if '$' in a:
            (o,i),(p,q)=a.split('$'),b.split('$');inner[o.split('.')[-1]+'.'+i]=p.split('.')[-1]+'.'+q;full[a.replace('$','.')]=b.replace('$','.')
        else: full[a]=b;short[a.split('.')[-1]]=b.split('.')[-1]
    def sub(m):
        x=m[0]
        if x[0]=='"' or x[:2] in('//','/*'): return x
        for k in(full,inner,short):
            if x in k: return k[x]
        for k in(full,inner,short):
            p=x
            while '.' in p:
                p=p.rsplit('.',1)[0]
                if p in k: return k[p]+x[len(p):]
        return x
    return re.sub(r'"(?:\\.|[^"\\\n])*"|//[^\n]*|/\*.*?\*/|(?<![\w.])[A-Za-z_]\w*(?:\.[A-Za-z_]\w*)*',sub,t,flags=re.S)
def tree(src,dst,v,loader):
    for d,_,ff in os.walk(src):
        for f in ff:
            t=process(open(d+'/'+f).read(),num(v),loader)
            if loader=='forge' and num(v)<11700 and f.endswith('.java'): t=oldnames(t)
            if t.strip(): w(dst+'/'+os.path.relpath(d,src)+'/'+f,t)
DESC="Remembers everything you left smelting, brewing and growing, and tells you when it's done."
def base(out,v,loader):
    """What every loader shares. Returns the folder and the mixins this version needs."""
    d=out+'/'+v
    for x in('src','gradle'):
        if os.path.isdir(d+'/'+x): shutil.rmtree(d+'/'+x)
    os.makedirs(d,exist_ok=True)
    for f in('LICENSE','.gitignore','gradlew','gradlew.bat'): shutil.copy(M+'/'+f,d)
    shutil.copytree(M+'/gradle',d+'/gradle')
    tree(M+'/src/main/java',d+'/src/main/java',v,loader)
    shutil.copytree(M+'/src/main/resources/assets',d+'/src/main/resources/assets')
    shutil.copytree(M+'/src/test',d+'/src/test')
    j=java(v);mix=['AbstractFurnaceMenuAccessor']+(['GameRendererInvoker'] if num(v)<12109 else [])
    w(d+'/src/main/resources/meanwhile.mixins.json',json.dumps({'required':True,'package':'dev.meanwhile.mixin','compatibilityLevel':f'JAVA_{j}','client':mix,'injectors':{'defaultRequire':1}},indent='\t')+'\n')
    return d
def harness(d,v,loader):
    tree(M+'/harness/java',d+'/src/harness/java',v,loader)
    w(d+'/src/harness/resources/harness.mixins.json',json.dumps({'required':True,'package':'dev.meanwhile.test.mixin','compatibilityLevel':f'JAVA_{java(v)}','client':['MouseAccessor'],'injectors':{'defaultRequire':1}}))
def neoforge(out,v,test):
    lo,hi,ver=NEOFORGE[v];n=num(v);j=java(v);d=base(out,v,'neoforge')
    name='neoforge.mods.toml' if n>=12005 else 'mods.toml'
    def toml(id,mixins,loader='javafml'):
        return f'''modLoader = "javafml"
loaderVersion = "[1,)"
license = "MIT"
issueTrackerURL = "https://github.com/Im4Theone/meanwhile/issues"

[[mods]]
modId = "{id}"
version = "${{version}}"
displayName = "Meanwhile"
displayURL = "https://im4theone.github.io/meanwhile/"
{"iconFile" if n>=260200 else "logoFile"} = "meanwhile.png"
authors = "Im4TheOne"
description = "{DESC}"

[[mixins]]
config = "{mixins}"

[[dependencies.{id}]]
modId = "neoforge"
type = "required"
versionRange = "[{'.'.join(ver.split('-')[0].split('.')[:2]) if n<260000 else v},)"
ordering = "NONE"
side = "CLIENT"

[[dependencies.{id}]]
modId = "minecraft"
type = "required"
versionRange = "{'['+lo+']' if lo==hi else '['+lo+','+hi+']'}"
ordering = "NONE"
side = "CLIENT"
'''
    w(d+'/src/main/resources/META-INF/'+name,toml('meanwhile','meanwhile.mixins.json'))
    shutil.copy(d+'/src/main/resources/assets/meanwhile/icon.png',d+'/src/main/resources/meanwhile.png')
    w(d+'/settings.gradle',"pluginManagement {\n\trepositories {\n\t\tgradlePluginPortal()\n\t\tmaven { url = 'https://maven.neoforged.net/releases' }\n\t}\n}\nplugins {\n\t// Downloads the right Java for older versions if you do not have it.\n\tid 'org.gradle.toolchains.foojay-resolver-convention' version '1.0.0'\n}\nrootProject.name = 'meanwhile'\n")
    rng=v if lo==hi else lo+'-'+hi
    w(d+'/gradle.properties',f"org.gradle.jvmargs=-Xmx3G\nminecraft_range={rng}\nneoforge_version={ver}\nmod_version=1.0.0\n")
    extra='' if not test else """
sourceSets { harness { compileClasspath += main.output + main.compileClasspath; runtimeClasspath += main.output + main.runtimeClasspath } }
neoForge { addModdingDependenciesTo(sourceSets.harness); mods { harness { sourceSet sourceSets.harness } }
	runs { client { gameDirectory = file('play'); loadedMods = [mods.meanwhile, mods.harness]; sourceSet = sourceSets.harness; programArguments.addAll('--width', '1280', '--height', '720'); jvmArgument('-Xmx1200M') } } }
"""
    w(d+'/build.gradle',f"""plugins {{
	id 'java-library'
	id 'net.neoforged.moddev' version '2.0.151'
}}
group = 'dev.meanwhile'
version = project.mod_version
base {{ archivesName = 'meanwhile' }}
// The file name says which versions of Minecraft it is for.
tasks.withType(AbstractArchiveTask).configureEach {{ archiveVersion = "${{project.mod_version}}-neoforge-mc${{project.minecraft_range}}" }}

neoForge {{
	enable {{
		version = project.neoforge_version
		// Skips decompiling the game, which makes the first build a lot faster.
		disableRecompilation = true
	}}
	runs {{ client {{ client() }} }}
	mods {{ meanwhile {{ sourceSet sourceSets.main }} }}
}}
repositories {{ mavenCentral() }}
dependencies {{
	testImplementation 'org.junit.jupiter:junit-jupiter:5.11.4'
	testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}}
test {{ useJUnitPlatform() }}
processResources {{
	def v = project.version
	inputs.property 'version', v
	filesMatching('META-INF/{name}') {{ expand 'version': v }}
}}
java {{
	toolchain.languageVersion = JavaLanguageVersion.of({j})
	withSourcesJar()
}}
tasks.withType(JavaCompile).configureEach {{ options.encoding = 'UTF-8' }}
jar {{ from('LICENSE') {{ rename {{ "${{it}}_meanwhile" }} }} }}
"""+extra)
    if test:
        harness(d,v,'neoforge')
        w(d+'/src/harness/resources/META-INF/'+name,toml('meanwhile_harness','harness.mixins.json').replace('${version}','1').replace('logoFile = "meanwhile.png"\n','').replace('iconFile = "meanwhile.png"\n',''))
def fabric(out,v,test):
    lo,hi,api=FABRIC[v];n=num(v);new=n>=260000;j=java(v)
    d=out+'/'+v
    for x in('src','gradle','build.gradle'):
        p=d+'/'+x
        if os.path.isdir(p): shutil.rmtree(p)
    os.makedirs(d,exist_ok=True)
    for f in('LICENSE','.gitignore','gradlew','gradlew.bat'): shutil.copy(M+'/'+f,d)
    shutil.copytree(M+'/gradle',d+'/gradle')
    tree(M+'/src/main/java',d+'/src/main/java',v,'fabric')
    shutil.copytree(M+'/src/main/resources/assets',d+'/src/main/resources/assets')
    shutil.copytree(M+'/src/test',d+'/src/test')
    mix=['AbstractFurnaceMenuAccessor']+(['GameRendererInvoker'] if n<12109 else [])
    w(d+'/src/main/resources/meanwhile.mixins.json',json.dumps({'required':True,'package':'dev.meanwhile.mixin','compatibilityLevel':f'JAVA_{j}','client':mix,'injectors':{'defaultRequire':1}},indent='\t')+'\n')
    mc=lo if lo==hi else f'>={lo} <={hi}'
    w(d+'/src/main/resources/fabric.mod.json',json.dumps({'schemaVersion':1,'id':'meanwhile','version':'${version}','name':'Meanwhile',
     'description':"Remembers everything you left smelting, brewing and growing, and tells you when it's done.",'authors':['Im4TheOne'],
     'contact':{'homepage':'https://im4theone.github.io/meanwhile/','sources':'https://github.com/Im4Theone/meanwhile'},'license':'MIT','icon':'assets/meanwhile/icon.png','environment':'client',
     'entrypoints':{'client':['dev.meanwhile.loader.FabricEntry']},'mixins':['meanwhile.mixins.json'],
     'depends':{'fabricloader':'>=0.14.0' if n<12005 else '>=0.15.10' if n<12111 else '>=0.18.4' if n<260300 else '>=0.20.0','minecraft':mc,'java':f'>={j}','fabric' if n<11902 else 'fabric-api':'*'}},indent='\t',ensure_ascii=False)+'\n')
    w(d+'/settings.gradle',"pluginManagement {\n\trepositories {\n\t\tmaven { name = 'Fabric'; url = 'https://maven.fabricmc.net/' }\n\t\tgradlePluginPortal()\n\t\tmavenCentral()\n\t}\n}\nrootProject.name = 'meanwhile'\n")
    w(d+'/gradle.properties',f"org.gradle.jvmargs=-Xmx3G\nminecraft_version={v}\nminecraft_range={v if lo==hi else lo+'-'+hi}\nloader_version=0.20.1\nloom_version=1.19.7\nfabric_api_version={api}\nmod_version=1.0.0\n")
    dep='implementation' if new else 'modImplementation'
    b=f"""plugins {{
	id 'net.fabricmc.fabric-loom{'' if new else '-remap'}' version "${{loom_version}}"
}}
group = 'dev.meanwhile'
version = project.mod_version
base {{ archivesName = 'meanwhile' }}
// The file name says which versions of Minecraft it is for.
tasks.withType(AbstractArchiveTask).configureEach {{ archiveVersion = "${{project.mod_version}}-fabric-mc${{project.minecraft_range}}" }}

repositories {{
	gradlePluginPortal()
	mavenCentral()
}}
dependencies {{
	minecraft "com.mojang:minecraft:${{project.minecraft_version}}"
{'' if new else chr(9)+'mappings loom.officialMojangMappings()'+chr(10)}	{dep} "net.fabricmc:fabric-loader:${{project.loader_version}}"
	{dep} "net.fabricmc.fabric-api:fabric-api:${{project.fabric_api_version}}"
	testImplementation 'org.junit.jupiter:junit-jupiter:5.11.4'
	testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}}
test {{ useJUnitPlatform() }}
processResources {{
	def v = project.version
	inputs.property 'version', v
	filesMatching('fabric.mod.json') {{ expand 'version': v }}
}}
tasks.withType(JavaCompile).configureEach {{
	options.encoding = 'UTF-8'
	options.release = name == 'compileTestJava' ? {max(17,j)} : {j}
}}
java {{ withSourcesJar() }}
jar {{ from('LICENSE') {{ rename {{ "${{it}}_meanwhile" }} }} }}
"""
    if test:
        tree(M+'/harness/java',d+'/src/harness/java',v,'fabric')
        w(d+'/src/harness/resources/harness.mixins.json',json.dumps({'required':True,'package':'dev.meanwhile.test.mixin','compatibilityLevel':f'JAVA_{j}','client':['MouseAccessor'],'injectors':{'defaultRequire':1}}))
        w(d+'/src/harness/resources/fabric.mod.json',json.dumps({'schemaVersion':1,'id':'meanwhile-harness','version':'1','name':'h','environment':'client','entrypoints':{'client':['dev.meanwhile.test.FabricHarness']},'mixins':['harness.mixins.json']}))
        run={8:8,16:17,17:17,21:21,25:25}[j]
        b+=f"""
sourceSets {{ harness {{ compileClasspath += main.output + main.compileClasspath; runtimeClasspath += main.output + main.runtimeClasspath }} }}
{'' if new else 'loom { mods { h { sourceSet sourceSets.harness } }; mixin { add(sourceSets.harness, "harness.refmap.json") } }'}
configurations {{ gameMods {{ transitive = true }} }}
dependencies {{ gameMods("net.fabricmc.fabric-api:fabric-api:${{project.fabric_api_version}}") {{ exclude module: 'fabric-loader' }} }}
tasks.register('harnessJar', Jar) {{ from sourceSets.harness.output; archiveClassifier = 'harness-dev' }}
{'' if new else '''tasks.register('harnessRemap', net.fabricmc.loom.task.RemapJarTask) { inputFile = harnessJar.archiveFile; archiveClassifier = 'harness'; dependsOn harnessJar; addNestedDependencies = false }'''}
tasks.register('play', net.fabricmc.loom.task.prod.ClientProductionRunTask) {{
	mods.from({'jar' if new else 'remapJar'}, {'harnessJar' if new else 'harnessRemap'}); mods.from(configurations.gameMods)
	javaLauncher = javaToolchains.launcherFor {{ languageVersion = JavaLanguageVersion.of({run}) }}
	runDir = file('play'); jvmArgs.add('-Xmx1200M'); useXVFB = false
	programArgs.addAll('--width', '1280', '--height', '720')
}}
"""
    w(d+'/build.gradle',b)
def forge(out,v,test):
    lo,hi,ver,pack=FORGE[v];n=num(v);j=java(v);d=base(out,v,'forge');srg=n<12005
    os.remove(d+'/src/main/resources/meanwhile.mixins.json')
    toml=f'''modLoader = "javafml"
loaderVersion = "[1,)"
license = "MIT"
issueTrackerURL = "https://github.com/Im4Theone/meanwhile/issues"

[[mods]]
modId = "meanwhile"
version = "${{version}}"
displayName = "Meanwhile"
displayURL = "https://im4theone.github.io/meanwhile/"
logoFile = "meanwhile.png"
authors = "Im4TheOne"
description = "{DESC}"
displayTest = "IGNORE_ALL_VERSION"

[[dependencies.meanwhile]]
modId = "forge"
mandatory = true
versionRange = "[{ver.split('.')[0]},)"
ordering = "NONE"
side = "CLIENT"

[[dependencies.meanwhile]]
modId = "minecraft"
mandatory = true
versionRange = "{'['+lo+']' if lo==hi else '['+lo+','+hi+']'}"
ordering = "NONE"
side = "CLIENT"
'''
    if test: toml+='\n[[mods]]\nmodId = "meanwhile_harness"\nversion = "1"\ndisplayName = "h"\n'
    w(d+'/src/main/resources/META-INF/mods.toml',toml)
    p={'pack_format':pack} if n<12109 else {'min_format':pack,'max_format':pack}
    w(d+'/src/main/resources/pack.mcmeta',json.dumps({'pack':{'description':'Meanwhile',**p}},indent='\t')+'\n')
    shutil.copy(d+'/src/main/resources/assets/meanwhile/icon.png',d+'/src/main/resources/meanwhile.png')
    w(d+'/settings.gradle',"pluginManagement {\n\trepositories {\n\t\tgradlePluginPortal()\n\t\tmaven { url = 'https://maven.minecraftforge.net/' }\n\t}\n}\nplugins {\n\t// Downloads the right Java for older versions if you do not have it.\n\tid 'org.gradle.toolchains.foojay-resolver-convention' version '1.0.0'\n}\nrootProject.name = 'meanwhile'\n")
    w(d+'/gradle.properties',f"org.gradle.jvmargs=-Xmx3G\nminecraft_version={v}\nforge_version={ver}\nmod_version=1.0.0\n")
    w(d+'/build.gradle',f"""plugins {{
	id 'java'
	id 'net.minecraftforge.gradle' version '7.0.42'
{chr(9)+"id 'net.minecraftforge.renamer' version '1.1.8'"+chr(10) if srg else ''}}}
group = 'dev.meanwhile'
version = project.mod_version
base {{ archivesName = 'meanwhile' }}
// The file name says which version of Minecraft it is for.
tasks.withType(AbstractArchiveTask).configureEach {{ archiveVersion = "${{project.mod_version}}-forge-mc${{project.minecraft_version}}" }}

minecraft {{
	mappings channel: 'official', version: project.minecraft_version
	runs {{
		configureEach {{
			workingDir = layout.projectDirectory.dir('{'play' if test else 'run'}'){chr(10)+chr(9)*3+"// These versions of Forge hide their launcher from the Gradle plugin."+chr(10)+chr(9)*3+"jvmArgs '--add-exports', 'cpw.mods.bootstraplauncher/cpw.mods.bootstraplauncher=ALL-UNNAMED'" if 11700<=n<11900 else ''}
		}}
{chr(9)*2+"// The launcher of these versions is not told where the mod is, so say it here."+chr(10)+chr(9)*2+"configureEach { environment 'MOD_CLASSES', 'meanwhile%%' + layout.buildDirectory.dir('classes/java/main').get().asFile }"+chr(10) if n in(12002,12004) else ''}		register('client') {{ {"args '--width', '1280', '--height', '720'; jvmArgs '-Xmx1200M'" if test else ''} }}
	}}
}}
repositories {{
	minecraft.mavenizer(it)
	maven fg.forgeMaven
	maven fg.minecraftLibsMaven
	mavenCentral()
}}
dependencies {{
	implementation minecraft.dependency("net.minecraftforge:forge:${{project.minecraft_version}}-${{project.forge_version}}")
	testImplementation 'org.junit.jupiter:junit-jupiter:5.11.4'
	testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}}
test {{ useJUnitPlatform() }}
processResources {{
	def v = project.version
	inputs.property 'version', v
	filesMatching('META-INF/mods.toml') {{ expand 'version': v }}
}}
java {{
	toolchain.languageVersion = JavaLanguageVersion.of({17 if j==16 else j})
	withSourcesJar()
}}
tasks.withType(JavaCompile).configureEach {{
	options.encoding = 'UTF-8'{chr(10)+chr(9)+'options.release = 16' if j==16 else ''}
}}
// Forge expects classes and resources of a mod in one folder while developing.
sourceSets.main.output.resourcesDir = sourceSets.main.java.destinationDirectory
jar {{ from('LICENSE') {{ rename {{ "${{it}}_meanwhile" }} }}{"; archiveClassifier = 'dev'" if srg else ''} }}
"""+("""// Players' games use Forge's own names for everything in Minecraft, so the finished jar gets those.
renamer.mappings.from minecraft.dependency.toSrgFile
renamer.classes(tasks.named('jar', Jar)) { archiveClassifier = '' }
""" if srg else ''))
    if test:
        tree(M+'/harness/java',d+'/src/main/java',v,'forge')
def small(out,v):
    p=out+'/'+v+'/gradle.properties';t=open(p).read().replace('-Xmx3G','-Xmx1800M');open(p,'w').write(t)
if __name__=='__main__':
    a=sys.argv[1:];test='--test' in a;a=[x for x in a if x!='--test'];out=a[0]
    make,known={'neoforge':(neoforge,NEOFORGE),'forge':(forge,FORGE)}.get(os.path.basename(out),(fabric,FABRIC))
    for v in a[1:] or known: make(out,v,test);test and small(out,v)
