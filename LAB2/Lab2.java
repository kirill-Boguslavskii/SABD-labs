import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Security;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.OutputEncryptor;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.bouncycastle.util.Store;

import org.bouncycastle.cms.CMSAlgorithm;
import org.bouncycastle.cms.CMSEnvelopedData;
import org.bouncycastle.cms.CMSEnvelopedDataGenerator;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.CMSTypedData;
import org.bouncycastle.cms.RecipientInformation;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.SignerInformationStore;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.bouncycastle.cms.jcajce.JceCMSContentEncryptorBuilder;
import org.bouncycastle.cms.jcajce.JceKeyTransEnvelopedRecipient;
import org.bouncycastle.cms.jcajce.JceKeyTransRecipientInfoGenerator;

public class Lab2 {

    // файлы сертификата и закрытого ключа (лежат рядом с программой)
    static final String FAJL_SERTIFIKATA = "public.cer";
    static final String FAJL_KLYUCHA = "private.p12";
    static final String PAROL = "password";   // пароль хранилища и ключа
    static final String PSEVDONIM = "baeldung"; // псевдоним ключа внутри хранилища

    public static void main(String[] args) throws Exception {
        // подключаем BouncyCastle как поставщика криптографии
        Security.addProvider(new BouncyCastleProvider());

        // загружаем сертификат и закрытый ключ из файлов
        X509Certificate sertifikat = zagruzitSertifikat();
        PrivateKey privatnyjKlyuch = zagruzitKlyuch();

        if (args.length == 1 && args[0].equals("test")) {
            proverka(sertifikat, privatnyjKlyuch);
            return;
        }

        // === ДЕМОНСТРАЦИЯ (то, что показываем на защите) ===
        String soobshchenie = "My password is 123456Seven";
        byte[] dannye = soobshchenie.getBytes("UTF-8");

        System.out.println("=== SHIFROVANIE / DESHIFROVANIE ===");
        System.out.println("Ishodnoe soobshchenie : " + soobshchenie);

        byte[] zashifrovano = zashifrovat(dannye, sertifikat);
        System.out.println("Zashifrovano (base64) : "
                + Base64.getEncoder().encodeToString(zashifrovano));

        byte[] rasshifrovano = rasshifrovat(zashifrovano, privatnyjKlyuch);
        System.out.println("Rasshifrovano         : " + new String(rasshifrovano, "UTF-8"));

        System.out.println();
        System.out.println("=== PODPIS / VERIFIKACIYA ===");

        byte[] podpisannoe = podpisat(dannye, sertifikat, privatnyjKlyuch);
        System.out.println("Dannye podpisany, razmer: " + podpisannoe.length + " bajt");

        boolean podpisVerna = proveritPodpis(podpisannoe);
        System.out.println("Podpis verna (verifikaciya): " + podpisVerna);
    }

    // загрузка сертификата X.509 из файла public.cer
    static X509Certificate zagruzitSertifikat() throws Exception {
        CertificateFactory fabrika = CertificateFactory.getInstance("X.509", "BC");
        try (FileInputStream vhod = new FileInputStream(FAJL_SERTIFIKATA)) {
            return (X509Certificate) fabrika.generateCertificate(vhod);
        }
    }

    // загрузка закрытого ключа из хранилища private.p12
    static PrivateKey zagruzitKlyuch() throws Exception {
        KeyStore hranilishche = KeyStore.getInstance("PKCS12");
        try (FileInputStream vhod = new FileInputStream(FAJL_KLYUCHA)) {
            hranilishche.load(vhod, PAROL.toCharArray());
        }
        return (PrivateKey) hranilishche.getKey(PSEVDONIM, PAROL.toCharArray());
    }

    // ШИФРОВАНИЕ: закрываем данные сертификатом (открытым ключом получателя)
    static byte[] zashifrovat(byte[] dannye, X509Certificate sertifikat) throws Exception {
        CMSEnvelopedDataGenerator generator = new CMSEnvelopedDataGenerator();
        generator.addRecipientInfoGenerator(
                new JceKeyTransRecipientInfoGenerator(sertifikat).setProvider("BC"));

        CMSTypedData soderzhimoe = new CMSProcessableByteArray(dannye);
        OutputEncryptor shifrovshchik = new JceCMSContentEncryptorBuilder(CMSAlgorithm.AES128_CBC)
                .setProvider("BC").build();

        CMSEnvelopedData konvert = generator.generate(soderzhimoe, shifrovshchik);
        return konvert.getEncoded();
    }

    // ДЕШИФРОВАНИЕ: открываем данные закрытым ключом
    static byte[] rasshifrovat(byte[] zashifrovano, PrivateKey klyuch) throws Exception {
        CMSEnvelopedData konvert = new CMSEnvelopedData(zashifrovano);
        RecipientInformation poluchatel =
                konvert.getRecipientInfos().getRecipients().iterator().next();
        return poluchatel.getContent(new JceKeyTransEnvelopedRecipient(klyuch).setProvider("BC"));
    }

    // ПОДПИСЬ: ставим цифровую подпись закрытым ключом, прикладываем сертификат
    static byte[] podpisat(byte[] dannye, X509Certificate sertifikat, PrivateKey klyuch)
            throws Exception {
        List<X509Certificate> spisok = new ArrayList<>();
        spisok.add(sertifikat);
        Store certs = new JcaCertStore(spisok);

        CMSSignedDataGenerator generator = new CMSSignedDataGenerator();
        ContentSigner podpisant = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC").build(klyuch);
        generator.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(
                new JcaDigestCalculatorProviderBuilder().setProvider("BC").build())
                .build(podpisant, sertifikat));
        generator.addCertificates(certs);

        CMSTypedData soderzhimoe = new CMSProcessableByteArray(dannye);
        CMSSignedData podpisannoe = generator.generate(soderzhimoe, true);
        return podpisannoe.getEncoded();
    }

    // ВЕРИФИКАЦИЯ: проверяем, что подпись подлинная (сертификатом из подписи)
    static boolean proveritPodpis(byte[] podpisannoe) throws Exception {
        CMSSignedData cms = new CMSSignedData(podpisannoe);
        SignerInformationStore podpisanty = cms.getSignerInfos();
        SignerInformation podpisant = podpisanty.getSigners().iterator().next();

        Store<X509CertificateHolder> certs = cms.getCertificates();
        X509CertificateHolder derzhatel =
                (X509CertificateHolder) certs.getMatches(podpisant.getSID()).iterator().next();

        return podpisant.verify(new JcaSimpleSignerInfoVerifierBuilder()
                .setProvider("BC").build(derzhatel));
    }

    // юнит-проверка: шифр/дешифр + подпись/верификация
    static void proverka(X509Certificate sertifikat, PrivateKey klyuch) throws Exception {
        byte[] dannye = "Test message 12345".getBytes("UTF-8");

        // 1) round-trip шифрования: зашифровали -> расшифровали -> должно совпасть
        byte[] zash = zashifrovat(dannye, sertifikat);
        byte[] rassh = rasshifrovat(zash, klyuch);
        boolean shifrOk = Arrays.equals(dannye, rassh);

        // 2) данные в зашифрованном виде не читаются открытым текстом
        boolean skryto = !new String(zash, "ISO-8859-1").contains("Test message");

        // 3) подпись создаётся и проходит верификацию
        byte[] podp = podpisat(dannye, sertifikat, klyuch);
        boolean podpisOk = proveritPodpis(podp);

        System.out.println("Shifrovanie -> deshifrovanie sovpalo: " + shifrOk);
        System.out.println("Zashifrovannye dannye nechitaemy:     " + skryto);
        System.out.println("Podpis sozdana i proshla proverku:    " + podpisOk);

        if (shifrOk && skryto && podpisOk) {
            System.out.println(">>> VSE PROVERKI PROYDENY");
        } else {
            System.out.println(">>> EST OSHIBKA");
        }
    }
}
