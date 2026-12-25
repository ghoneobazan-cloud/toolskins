toolskins/
├─ build.gradle, settings.gradle, gradle.properties
├─ generate_assets.py
├─ .github/workflows/build.yml
└─ src/
   ├─ main/resources/
   │  ├─ fabric.mod.json
   │  └─ assets/toolskins/…            (создаёт скрипт)
   └─ client/
      ├─ resources/toolskins.client.mixins.json
      └─ java/com/toolskins/client/
         ├─ ToolSkinsClient.java
         ├─ config/SkinConfig.java
         ├─ gui/SkinScreen.java
         ├─ mixin/ItemModelManagerMixin.java
         └─ skin/ToolCategory.java, SkinManager.java
