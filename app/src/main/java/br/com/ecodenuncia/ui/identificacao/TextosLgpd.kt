package br.com.ecodenuncia.ui.identificacao

import br.com.ecodenuncia.BuildConfig
import br.com.ecodenuncia.data.PerfilRepository

/**
 * Textos do aviso de privacidade (LGPD – Lei nº 13.709/2018).
 *
 * IMPORTANTE: este texto é um MODELO. Antes de usar o app com o público, peça para a
 * direção da escola/instituição (ou alguém da área jurídica) revisar e completar.
 * Sempre que mudar o texto, aumente PerfilRepository.VERSAO_TERMO para que todos aceitem de novo.
 */
object TextosLgpd {

    val controlador: String
        get() = BuildConfig.CONTROLADOR_NOME.ifBlank { "Equipe do projeto EcoDenúncia" }

    val contato: String
        get() = BuildConfig.CONTATO_PRIVACIDADE.ifBlank { "o e-mail informado pela equipe do projeto" }

    /** Resumo mostrado na tela de identificação, antes do aceite. */
    val resumo: List<Pair<String, String>>
        get() = listOf(
            "Quais dados" to "Nome, cidade e bairro (obrigatórios); telefone e e-mail (opcionais). " +
                "Nas denúncias: fotos, localização GPS, endereço aproximado, data e hora.",
            "Para quê" to "Identificar quem fez a denúncia, permitir contato para confirmar as informações " +
                "e encaminhar o caso aos órgãos ambientais competentes.",
            "Quem vê" to "Somente os administradores autorizados do EcoDenúncia e, quando necessário, " +
                "o órgão público que vai apurar a denúncia. Seus dados não são vendidos nem usados para propaganda.",
            "Base legal" to "Seu consentimento (art. 7º, I, da LGPD). Você pode revogá-lo quando quiser.",
            "Seus direitos" to "Ver, corrigir ou apagar seus dados e revogar o consentimento a qualquer momento, " +
                "na opção \"Meus dados\" do app ou pelo contato: $contato.",
        )

    /** Política completa (tela "Política de privacidade"). */
    val politica: List<Pair<String, String>>
        get() = listOf(
            "1. Quem é o responsável pelos dados" to
                "O controlador dos dados é: $controlador. Contato para assuntos de privacidade: $contato.",
            "2. Quais dados coletamos" to
                "• Identificação do denunciante: nome completo, cidade e bairro onde mora (obrigatórios).\n" +
                "• Contato (opcional): telefone/WhatsApp e e-mail.\n" +
                "• Dados da denúncia: fotos, localização do GPS, endereço aproximado do local, data, hora, " +
                "tipos de dano, gravidade e descrição.\n" +
                "• Dados técnicos: um identificador aleatório criado pelo app (não é o número do celular) " +
                "e as datas de acesso.",
            "3. Para que usamos" to
                "• Registrar e organizar as denúncias ambientais.\n" +
                "• Saber quem fez cada denúncia e, se você informar contato, falar com você para confirmar detalhes.\n" +
                "• Encaminhar as informações aos órgãos competentes (ex.: secretarias de meio ambiente, " +
                "órgãos de fiscalização, Ministério Público).\n" +
                "• Produzir relatórios e estatísticas sobre as áreas afetadas.",
            "4. Base legal" to
                "Tratamos seus dados com base no seu consentimento (art. 7º, I, e art. 8º da LGPD), " +
                "dado ao marcar a caixa de aceite. Você pode revogar o consentimento a qualquer momento (art. 8º, § 5º).",
            "5. Com quem compartilhamos" to
                "• Administradores autorizados do EcoDenúncia, que acessam o painel com um código enviado ao e-mail deles.\n" +
                "• Órgãos públicos competentes, somente para apurar a denúncia. Os relatórios podem ser gerados " +
                "sem os dados pessoais do denunciante.\n" +
                "• Serviços do Google (Planilhas, Drive e Gmail), onde os dados ficam armazenados na conta do projeto. " +
                "Esses servidores podem ficar fora do Brasil (transferência internacional, art. 33 da LGPD).",
            "6. Por quanto tempo guardamos" to
                "Enquanto for necessário para apurar a denúncia e prestar contas aos órgãos competentes, ou até você " +
                "pedir a exclusão. Depois disso, as denúncias podem ser mantidas sem dados pessoais (anonimizadas) " +
                "para estatísticas.",
            "7. Seus direitos (art. 18 da LGPD)" to
                "Você pode pedir: confirmação de que tratamos seus dados; acesso aos dados; correção de dados " +
                "incompletos ou errados; anonimização, bloqueio ou eliminação de dados desnecessários; informação " +
                "sobre com quem compartilhamos; e revogação do consentimento. No app, use \"Meus dados\" para " +
                "corrigir ou apagar seus dados. Também é possível reclamar à Autoridade Nacional de Proteção de Dados (ANPD).",
            "8. Segurança" to
                "O painel de administração só abre com um código enviado ao e-mail de administradores cadastrados. " +
                "A comunicação com a central é criptografada (HTTPS). Mesmo assim, nenhum sistema é 100% seguro: " +
                "evite fotografar o rosto de pessoas ou placas de veículos sem necessidade.",
            "9. Crianças e adolescentes" to
                "Menores de 18 anos só devem usar o app com autorização do responsável legal, " +
                "considerando sempre o melhor interesse da criança e do adolescente (art. 14 da LGPD).",
            "10. Alterações deste aviso" to
                "Versão ${PerfilRepository.VERSAO_TERMO}. Se o aviso mudar, o app pedirá seu aceite de novo.",
        )
}
