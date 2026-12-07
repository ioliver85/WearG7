# Fuentes y bases del estudio

Fecha de consulta: 2026-10-29 (Europe/Madrid). Estado inicial: HEAD `25f44f6c78ad9d96ee52191f6cf7e937634ea39f`, rama `001-existing-pairing-baseline`, salida de estado `?? specs/`, sin diferencias versionadas. Se conservan las especificaciones sin registrar. No se configura remoto, no se hace commit y no se modifica código.

La API pública de GitHub confirmó el commit `d8233ce3fe18ae57031a670c0c23677426733830` de j-kaltes/Juggluco. Se mantiene la revisión candidata; no se sustituye por la rama actual. Los archivos externos se consultan en una copia temporal fuera del repositorio, no se incorporan ni distribuyen con WearG7.

## Huellas iniciales de aplicación y configuración

La ruta y el hash no contienen credenciales ni datos personales. Se excluyen artefactos build y configuraciones locales ignoradas; no se lee el contenido de secretos.

| Ruta | SHA-256 inicial |
| --- | --- |
| `app/build.gradle.kts` | `D71076FA50D8D65C206F5734ACED6296D12DDB51B6DB271AFC9CF5176D47701D` |
| `app/proguard-rules.pro` | `D5B174EFAA82E807EB9CA4EDC68C19980AC4604A55BBF2D4957C60DDC9C8488A` |
| `app/src/main/AndroidManifest.xml` | `083CB6CDB662979B282CE708D32231DFA0896397C1FD2D75E5D54A9F134C1411` |
| `app/src/main/java/com/example/wearg7/MainActivity.kt` | `3E0DE586D075CC9C1D1707ADE7BADC91ADE2BEC6A319AD3C18D2E87E6464D0CC` |
| `app/src/main/java/com/example/wearg7/MainViewModel.kt` | `00C98475BB6006BD50FA36747772A582B00CF9E0FFB3512AC137CFEED0A7981C` |
| `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt` | `045216F765DEBBC2FE7FEAE6447FDAE16E465C22B025173D52AE438C40DC38F5` |
| `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` | `A6EAFCEA01C096F2C63BD615C6B2DB123DC1461D2A4A452D7EDE0726C4438CF2` |
| `app/src/main/java/com/example/wearg7/bluetooth/G7GattUuids.kt` | `3AE0B066B492F111DFEC4E9D98F336C4450147E365F17D68709AC4C6213EA3A8` |
| `app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt` | `A9C901516FC528D0A74A94CF7675103315F7177E884BF409980AD0481CE8D8B0` |
| `app/src/main/java/com/example/wearg7/crypto/AesChallenge.kt` | `B7F041D470555F1C4BA798330630416116D32CE30B4676E7A285F7CEFEAA31E5` |
| `app/src/main/java/com/example/wearg7/crypto/EcdsaSignatureCodec.kt` | `2E513B5D55BA1BEDF1DF82A77BC086486D0A5B7C187E2737D73F8DB3F90A1A8D` |
| `app/src/main/java/com/example/wearg7/crypto/G7CertificateAuthenticator.kt` | `C8A74896B7A181BBF9061F111F9CA9BB1BF702980B7B2F2BE065D5B02EDEF69C` |
| `app/src/main/java/com/example/wearg7/crypto/G7JPake.kt` | `046693A437CBE1DE3EC0E7B5575C484212626B91263F0F7970D38C469D31E982` |
| `app/src/main/java/com/example/wearg7/crypto/G7PairingData.kt` | `0B96815663A482A65F1FB07279E9D8EC2FE0B115E0487C7C66CB4E836DE5E114` |
| `app/src/main/java/com/example/wearg7/crypto/P256.kt` | `55F0E49DEF3050EF2BE6F713CAB6E47200E5C89B236D92806410CCE2C829B0FA` |
| `app/src/main/java/com/example/wearg7/crypto/PinCodec.kt` | `36D23A10A512839FC1DF5C245AFD2B42539C27CE30DE59BE7A217A3CB9182013` |
| `app/src/main/java/com/example/wearg7/crypto/Sha256.kt` | `B5CD05B4D82397B342DAB012EEC8357DD1D45DF8532FD783BAB16260322C7914` |
| `app/src/main/java/com/example/wearg7/crypto/SharedKeyDeriver.kt` | `3D0198043BE4FF23694C8487B668ECC45DA48E1A092DF63D0A7DFB394CC0B15E` |
| `app/src/main/java/com/example/wearg7/crypto/ZeroKnowledgeProof.kt` | `C6BD08F61358FBBCC7E5CD677B9249C7809B2522D067550FCF8096B24D0BB040` |
| `app/src/main/java/com/example/wearg7/glucose/G7BackfillParser.kt` | `4C9D9863BE9C6943A42084C0A96CC12B852906C403309690A733824BD97689BC` |
| `app/src/main/java/com/example/wearg7/glucose/G7EgvParser.kt` | `7BC579207DCE80CC3FCA8968C1FF953E2C62C49DF3841E7E18F0F1776E6B09F7` |
| `app/src/main/java/com/example/wearg7/glucose/GlucoseReading.kt` | `B902CD76D8BBB356DE53011B275E545C07104B83326D273FE8586C163C97B725` |
| `app/src/main/java/com/example/wearg7/logging/G7Logger.kt` | `6D6B3BDDA1E8562AC8E976223DC412BF36401DD43B6C74AA286F6C938036B367` |
| `app/src/main/java/com/example/wearg7/protocol/G7Commands.kt` | `5D1CCDE1D31EAA6F6E4EFC16B22041178EFE4CBC8CAF9A92FD5D62D872D9301B` |
| `app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt` | `8E07740C673ADC02FF4543A558CF333A6677ADCD6BDA920CDFD7AE1601A8C25E` |
| `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt` | `F233E7E6352DE658022E6FB8C877FDD379B3C042E2275B78760B63BE840BEA3A` |
| `app/src/main/java/com/example/wearg7/protocol/G7ProtocolException.kt` | `58FCA2950E86F9830D36BBF6D1833C8BD1B29D3367EACFE8B5C3D6BFB6A871C9` |
| `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` | `5E4A43E46C0BC38ED9E7DDA0B35C3970ED4748C410CA30CBEFB497253528A135` |
| `app/src/main/java/com/example/wearg7/protocol/G7Transport.kt` | `5252C21DC0A366ACC0142D483EC053E44FA041B175283EC3306368CE3DD1BD0C` |
| `app/src/main/java/com/example/wearg7/protocol/PacketAssembler.kt` | `28B11BC5AC1687624A9217926D8D8F6C9D4DD82BC8A4FABA6EBE2286DF4401AC` |
| `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt` | `A3EFF6FB44D138E4EC2E1552D52CCF17722BBE877B6A226DDF43EDF87D5862CF` |
| `app/src/main/java/com/example/wearg7/storage/CredentialStore.kt` | `8D54B0DEB52033C08D4578A989B46AEE92C2C08E3CE5FC798ABD6B87A60CBA03` |
| `app/src/main/java/com/example/wearg7/storage/G7Credentials.kt` | `791E46C4D48F78A9CFCEA5FE670BFEA818EDE763A2F2EC545B51C613B671AA65` |
| `app/src/main/java/com/example/wearg7/ui/ConnectionScreen.kt` | `B3987574550CDD25E806B447A1A6B1C9D6219D9CBEF734C820BC0F5F0862E882` |
| `app/src/main/java/com/example/wearg7/ui/G7App.kt` | `F7A17F76A75F3E7F581D5CA01736FB5BAB7D1DC24FB6C9AA458B86CA6E343F98` |
| `app/src/main/java/com/example/wearg7/ui/G7Theme.kt` | `FD4F4453A61D24D178CA68577E0ED9930233F2891D0B1539D738942269899EFE` |
| `app/src/main/java/com/example/wearg7/ui/G7UiState.kt` | `47AEA64C35173A1D387F09ADB92CA731827FCBF74E7642ABAAE3C7D49E9755C7` |
| `app/src/main/java/com/example/wearg7/ui/GlucoseScreen.kt` | `E451A231D5E1516EAE6EB8A07A05B14EC82A961F4E1CD9C91FAA4D22AD0DE391` |
| `app/src/main/java/com/example/wearg7/ui/PairingScreen.kt` | `84692B00830121E74FB363E0F0EA6F4EEEF00B6D81DF94AA180A8A4A15D427D7` |
| `app/src/main/res/values/strings.xml` | `C29F5E0EE5D05FB71AAAC88D2EABFE0CFC2C8BC3BCF6F579D2D1144992A8557B` |
| `app/src/main/res/values/themes.xml` | `E3194A7BF5ED88BCFFCA235F7F8CC2DED854903CC479C502F00506295EB32BFF` |
| `app/src/test/java/com/example/wearg7/bluetooth/G7GattUuidsTest.kt` | `887372316E9EECB9D256A2D5B703E95A25E6CE5723C6750BB1F24E33D42D5D4E` |
| `app/src/test/java/com/example/wearg7/crypto/AesChallengeTest.kt` | `F6D4056477DDF6D5C8028E67973F977D6AAFB2B12AED9CE80509514B367EA771` |
| `app/src/test/java/com/example/wearg7/crypto/EcdsaSignatureCodecTest.kt` | `9E0A206776F35022EAC9554139447A96F8B1A6C66F4E9CC95D085FB9E5F3ABE3` |
| `app/src/test/java/com/example/wearg7/crypto/G7JPakeTest.kt` | `72DA576520A8C18C33D90F708A7A7F417AFC674488AE22AF53806AD14D67925C` |
| `app/src/test/java/com/example/wearg7/crypto/P256Test.kt` | `C06510C46F7D1681F144AD09AF3C336183558E426508E83E9E0E482992300686` |
| `app/src/test/java/com/example/wearg7/crypto/PinCodecTest.kt` | `6857329035097F78C2BB48F16601CE8284FA64503E70739772FA3E40E8D8A4EF` |
| `app/src/test/java/com/example/wearg7/crypto/Sha256Test.kt` | `CD70F167235F6C8F9972C67EB60068FD73F70C5EF41289531C0C5954FF623DF1` |
| `app/src/test/java/com/example/wearg7/crypto/SharedKeyDeriverTest.kt` | `5FC3F160B5DF98A265C141305BF088294817BD5C3E81285E5E556B82C72DAAA9` |
| `app/src/test/java/com/example/wearg7/crypto/ZeroKnowledgeProofTest.kt` | `27B2664620DA9340D81A1D412912ED6312CE129DB4E3F6B7C393C997BE04729D` |
| `app/src/test/java/com/example/wearg7/glucose/G7EgvParserTest.kt` | `487D8BF9E48B423E15F30CB7D65F0420EC318A8D47F8D6A5505CEB5DAE5E4616` |
| `app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt` | `F1C40DE413B8F6F1F69860BAE9EDE6E8DC2F9F740FDE935F49D5B59720D37682` |
| `app/src/test/java/com/example/wearg7/protocol/PacketAssemblerTest.kt` | `A9C150B38657F9FD3B6B3B279E01CD4F79F37B0DCF940BBB0950AAA4924BBC09` |
| `app/src/test/java/com/example/wearg7/ui/G7UiStateTest.kt` | `FD1EF83D86611FF9D311DEB14C3CE2CF729F7D843FFC565E6254023C5AF448A3` |
| `build.gradle.kts` | `19CFDB29F1B9138DDF7EB2261A7AC8CBB6E803E2A29FDFE1C5B180D75DF2C25C` |
| `settings.gradle.kts` | `B7D9073D95D5FC9E7CA41D087E9B1BAF3BA5B1CE3B0EE7C8D920E35A53D362BB` |
| `gradle.properties` | `BAC7DB3F18E978ACA2D71BAD4AA78A96B41CF9829AD6EB1FD47F9C2E93D8027E` |
| `gradlew` | `FB68DEBC1B1ACF8EC55DC0D5E5495E1DEDD0BD6B61F304BEE61613EEB2BD9B92` |
| `gradlew.bat` | `FEDAD02C18E266EC094995A5751B7FE1EB6E74F66BF75DB64FAE2E50EB22C234` |
| `.gitignore` | `0C404554DA763BD322EB1F8D42A7D00EEEFF6F85141BABFDE95180FE1C361E24` |
| `gradle/wrapper/gradle-wrapper.jar` | `B3A875DDC1F044746E1B1A55F645584505F4A10438C1AFEA9F15E92A7C42EC13` |
| `gradle/wrapper/gradle-wrapper.properties` | `4E6A99E6CD0CC277AC2EE1380D7EB1AA2F9CBC2771ED00B1927DFD58D2F19793` |


## Registro de fuentes externas

Todas las fuentes siguientes fueron descargadas y leídas por inspección selectiva de símbolos y llamadas en esta ejecución; la lectura no es prueba del sensor. Los intervalos indican líneas en la revisión fijada. Las cabeceras GPL de los archivos candidatos también se revisaron.

### SRC-01

- Origen: [Common/src/dex/java/tk/glucodata/DexGattCallback.java](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: onDescriptorWrite 99–153; fases y envío 308–417; autenticación 430–707; callbacks 710–807; bonding/UUID 820–924; certificados 945–948; cierre 953–971.
- SHA-256 del archivo consultado: `7529D83977197C6D3E0C2958BE544F4D64BE4EEE13B6CA77E974D19CCC3668AD`.

### SRC-02

- Origen: [Common/src/main/cpp/dexcom/ecJPake.cpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/ecJPake.cpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: setnum/mkhash 255–355; PCert 359–435; ronda 3/derivación 437–548; verificación 551–583; claves 588–606; mkkeyC/getchallenge 610–662; AES 672–682; PIN 813.
- SHA-256 del archivo consultado: `5CDA2598DC250DAA54DFB3739FD63E9241A779901D3CE85E543867E4123203C5`.

### SRC-03

- Origen: [Common/src/main/cpp/dexcom/java.cpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/java.cpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: glucoseinput/actual 81–187; dexcomProcessData 193–222; dexPutPubKey 429–461; makeRound 470–499; desafío/AES 506–541; tamaño certificado 546–569; dexCandidate 603–711.
- SHA-256 del archivo consultado: `C06A7116DE4E2A15022E9DAE486C266CDF5B67467F089115D1A72EB83759DDA8`.

### SRC-04

- Origen: [Common/src/main/java/tk/glucodata/SuperGattCallback.java](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/java/tk/glucodata/SuperGattCallback.java).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: reconnect/close/connectDevice 116–220 y 586–685; suscripciones CCCD 754–817.
- SHA-256 del archivo consultado: `B3DDDECF696F6ED0ABEF973ED36FCB7D038781F5AE90D6A2B877795A4B5FD2CA`.

### SRC-05

- Origen: [Common/src/main/java/tk/glucodata/SensorBluetooth.java](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/java/tk/glucodata/SensorBluetooth.java).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: getCallback/checkdevice 150–210; Scanner21 226–347; temporización 77–78.
- SHA-256 del archivo consultado: `86D0D2E83487A3BD32FFCC3085F1BF6678FD488D3BA984C8DA6EDD2D153F79DD`.

### SRC-06

- Origen: [Common/src/main/cpp/SensorGlucoseData.hpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/SensorGlucoseData.hpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: getDexPin 1090–1092; dependencia de almacenamiento nativo.
- SHA-256 del archivo consultado: `8092DBE9889E5DEF2A4101549738A69552DCB8FCC4C17F0069E453CFD0D0BDB6`.

### SRC-07

- Origen: [Common/src/main/cpp/dexcom/types.hpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/types.hpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: curveNID y getgroup; wrappers de puntos y números.
- SHA-256 del archivo consultado: `CA927C0D91925B0F0075CAC2C896A71CDE577663C1EC9E68A314E2E97FA6F888`.

### SRC-08

- Origen: [Common/src/main/java/tk/glucodata/Natives.java](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/java/tk/glucodata/Natives.java).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: declaraciones dexPutPubKey, makeRound12bytes, makeRound3bytes, dexChallenger, dex8AES y dexcomProcessData.
- SHA-256 del archivo consultado: `4CEEC765C5201D57FB5C36901D2D51D301CBBE6DADAAF6AAE6F143DC315E136F`.

### SRC-09

- Origen: [Common/src/main/java/tk/glucodata/Random.java](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/java/tk/glucodata/Random.java).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: fillbytes y SecureRandom.
- SHA-256 del archivo consultado: `95144C63A1A3F90BDC63C3D60E836A8FD2FD12037207316AC5E18B64193B5058`.

### SRC-10

- Origen: [Common/src/main/cpp/net/watchserver/cryptopen.cpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/net/watchserver/cryptopen.cpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: dlopener 83–165; opencrypto 168–174; carga dinámica de bibliotecas.
- SHA-256 del archivo consultado: `DF597EAC527B3A3D982F37CC84FA84F9856C53C6EB7C7B67C1DF8F414ED67D55`.

### SRC-11

- Origen: [Common/src/main/cpp/include/openssl/ec.h](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/include/openssl/ec.h).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: cabecera de licencia 1–9; contrato EC_POINT_cmp 717–725.
- SHA-256 del archivo consultado: `2A2D02E5C3B982AB2BD0D4E0A1C56E3DAA3470C165AAE427211A529B7DAD8B06`.

### SRC-12

- Origen: [LICENSE.txt](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/LICENSE.txt).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: GPLv3: permisos sección 2; conservación de avisos sección 4; modificaciones sección 5; binarios/fuente sección 6; biblioteca de sistema sección 1.
- SHA-256 del archivo consultado: `3972DC9744F6499F0F9B2DBF76696F2AE7AD8AF9B23DDE66D6AF86C9DFB36986`.

### SRC-13

- Origen: [Common/src/main/cpp/CMakeLists.txt](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/CMakeLists.txt).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: selección DEXCOM, dexcom/ecJPake.cpp y dexcom/java.cpp; cryptopen y grafo de módulos nativos.
- SHA-256 del archivo consultado: `1540E6EC0DDDEA6F371CCB4C5467EF72C958E85DF53AD6636207F525BFF369F7`.

### SRC-14

- Origen: [Common/build.gradle](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/build.gradle).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: source sets dex/nodex, dependencias y construcción de múltiples variantes.
- SHA-256 del archivo consultado: `B3C277F61BFEAD70119D16F48AC1C5B1C7C2FABAC1D2FF587D307C96AAC5C739`.

### SRC-15

- Origen: [Common/src/main/cpp/dexcom/ecJPake.hpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/ecJPake.hpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: PCert y KeyPair; avisos de licencia.
- SHA-256 del archivo consultado: `98E8CF89F567E3D1CDAE66F8B678F985A06963FFD1E9E927219B6011A18BE596`.

### SRC-18

- Origen: [Common/src/main/cpp/dexcom/cryptodecl.hpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/cryptodecl.hpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: declaración de punteros de funciones criptográficas.
- SHA-256 del archivo consultado: `D057CEACE2BD17AEFC5617E5F83D14228805D46600D5F7E7C2D9EF0EB5016420`.

### SRC-19

- Origen: [Common/src/main/cpp/dexcom/cryptodef.h](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/cryptodef.h).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: mapeo de llamadas a punteros dinámicos.
- SHA-256 del archivo consultado: `FD57F8E8A488EA75D13B181F290D53B7497F159F8DCAFBD4689173BE116F74BA`.

### SRC-20

- Origen: [Common/src/main/cpp/dexcom/DexContext.hpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/DexContext.hpp).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: dos claves locales, PIN y tres paquetes recibidos.
- SHA-256 del archivo consultado: `53FB631BB6CC880A21D6652F8D434475BF407D49DAC9E22DF7115F543AA25B5E`.

### SRC-21

- Origen: [Common/src/main/cpp/include/openssl/opensslv.h](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/include/openssl/opensslv.h).
- Revisión: `d8233ce3fe18ae57031a670c0c23677426733830`; consulta 2026-10-29; acceso verificado.
- Símbolos/localizadores: cabecera y macro de versión 1.1.1l en líneas 42–43; no demuestra qué biblioteca se carga.
- SHA-256 del archivo consultado: `0BC426B46D9BEF92180D5D4F520A046802C422AF79486578C7E25AFCF6DFC68D`.

### SRC-16

[FAQ oficial GNU: uso privado y distribución](https://www.gnu.org/licenses/gpl-faq.en.html#GPLRequireSourcePostedPublic), consultada 2026-10-29 mediante búsqueda web. Localizador: pregunta GPLRequireSourcePostedPublic y apartados de distribución. Es fuente interpretativa del licenciante, no revisión inmutable del protocolo. La URL sin sufijo .en dio timeout; se recuperó la versión inglesa oficial. El texto de licencia aplicable al commit está fijado en SRC-12. No es un bloqueo de acceso restante.

### SRC-17

[Licencia oficial Bouncy Castle](https://www.bouncycastle.org/about/license/), consultada 2026-10-29, apartados LICENSE y Third party licenses. Página dinámica: contexto de la dependencia existente, no prueba de la licencia exacta del artefacto 1.85.2; esa verificación queda en UNC-05.

### SRC-22

[Common/src/main/cpp/LICENSE.txt](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/LICENSE.txt) fue consultado en la misma revisión. Su hash coincide con SRC-12. Es GPLv3; no elimina las licencias distintas de cabeceras OpenSSL ni resuelve la procedencia del material de firma.

## Fuentes locales

Todas en HEAD `25f44f6c78ad9d96ee52191f6cf7e937634ea39f`, inspeccionadas de nuevo el 2026-10-29. Sin diferencias iniciales de aplicación. Los hashes iniciales anteriores permiten identificar contenido exacto. Las rutas siguientes son relativas a esta feature; los símbolos permiten localización independiente de líneas.

### SRC-L01

[G7Scanner.kt](../../app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt): scanResults/findSensor, líneas 45–77; filtro, primer candidato y 12 segundos.

### SRC-L02

[G7GattUuids.kt](../../app/src/main/java/com/example/wearg7/bluetooth/G7GattUuids.kt): UUID y validateDexcomServices. [G7Commands.kt](../../app/src/main/java/com/example/wearg7/protocol/G7Commands.kt): StartRound1/2/3.

### SRC-L03

[G7GattClient.kt](../../app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt): connectAndDiscover 32–47, callbacks 62–200, enableNotifications/write 203–251, enableAuthenticationNotifications/close 328–335.

### SRC-L04

[G7PairingEngine.kt](../../app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt): pair 21–85 y transporte/ensamblado. [G7StateMachine.kt](../../app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt): startDiscovery, save y finally/close.

### SRC-L05

[G7JPake.kt](../../app/src/main/java/com/example/wearg7/crypto/G7JPake.kt): Packet, createDexcomRound3Packet, deriveSharedPoint y verifyPacket. [ZeroKnowledgeProof.kt](../../app/src/main/java/com/example/wearg7/crypto/ZeroKnowledgeProof.kt): challenge/withLengthPrefix. [P256.kt](../../app/src/main/java/com/example/wearg7/crypto/P256.kt): serialización fija y randomScalar. [PinCodec.kt](../../app/src/main/java/com/example/wearg7/crypto/PinCodec.kt) y [SharedKeyDeriver.kt](../../app/src/main/java/com/example/wearg7/crypto/SharedKeyDeriver.kt): PIN y SHA-256/X.

### SRC-L06

[AesChallenge.kt](../../app/src/main/java/com/example/wearg7/crypto/AesChallenge.kt): response/verify. [EcdsaSignatureCodec.kt](../../app/src/main/java/com/example/wearg7/crypto/EcdsaSignatureCodec.kt): conversiones. [G7CertificateAuthenticator.kt](../../app/src/main/java/com/example/wearg7/crypto/G7CertificateAuthenticator.kt): marcador sin implementación. [G7BondManager.kt](../../app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt): consulta de estado.

### SRC-L07

[G7EgvParser.kt](../../app/src/main/java/com/example/wearg7/glucose/G7EgvParser.kt): parse 9–30. [PacketAssembler.kt](../../app/src/main/java/com/example/wearg7/protocol/PacketAssembler.kt): append/fragment, descarte de sobrantes.

### SRC-L08

[G7App.kt](../../app/src/main/java/com/example/wearg7/ui/G7App.kt), [G7UiState.kt](../../app/src/main/java/com/example/wearg7/ui/G7UiState.kt), [GlucoseScreen.kt](../../app/src/main/java/com/example/wearg7/ui/GlucoseScreen.kt), [G7ConnectionService.kt](../../app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt), [CredentialStore.kt](../../app/src/main/java/com/example/wearg7/storage/CredentialStore.kt): navegación, resultado local, esqueletos y save/load/clear.

### SRC-L09

[G7PairingEngineTest.kt](../../app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt), [G7JPakeTest.kt](../../app/src/test/java/com/example/wearg7/crypto/G7JPakeTest.kt), [G7EgvParserTest.kt](../../app/src/test/java/com/example/wearg7/glucose/G7EgvParserTest.kt), [PacketAssemblerTest.kt](../../app/src/test/java/com/example/wearg7/protocol/PacketAssemblerTest.kt): inspección de escenarios sintéticos, sin ejecución nueva.

### SRC-L10

[Gradle app](../../app/build.gradle.kts), [Gradle raíz](../../build.gradle.kts), [manifest](../../app/src/main/AndroidManifest.xml) y [.gitignore](../../.gitignore). Sin licencia raíz encontrada al inspeccionar archivos raíz y nombres LICENSE/COPYING/NOTICE; no se infiere de ello permiso para relicenciar aportaciones ajenas. Los ignores cubren build, cachés, SDK local, claves, logs y entornos; no faltan patrones críticos para esta entrega Markdown. No hay Docker, ESLint, publicación npm ni Terraform en el alcance; no se añaden ignores ajenos.

### SRC-L11

[Inventario previo](../001-existing-pairing-baseline/inventory.md) y [validación histórica](../001-existing-pairing-baseline/validation.md): contexto revalidado por SRC-L01 a SRC-L10; 23 pruebas históricas no ejecutadas en esta feature y registros físicos aún pendientes.
