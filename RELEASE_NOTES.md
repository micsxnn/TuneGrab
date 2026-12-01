## v0.25.0

### O nome da música coube inteiro

- **No player, o título não quebra mais**: era duas linhas e cortava no meio. Agora é uma linha só, andando da direita pra esquerda sem parar — dá pra ler o nome inteiro, inclusive os longos com feats e "(Ao Vivo)".
- **Nas listas, uma linha também**: Downloads, Favoritos, Biblioteca e Busca cortam o nome com "..." em vez de empurrar o card pra duas linhas. Card com nome comprido deixa de ficar mais alto que os vizinhos.

### Os botões de 10 segundos ficaram limpos

- **Só a seta**: os botões de voltar e avançar 10 segundos do player de vídeo tinham o número "10" desenhado dentro do ícone. O número saiu e sobrou a seta circular, que já diz o que o botão faz.

### Miniatura de vídeo, igual no YouTube

- **Biblioteca e Downloads** mostram o quadro do vídeo ao lado do nome — dá pra reconhecer o vídeo sem ler.
- **Sai do próprio arquivo**: a miniatura é um quadro tirado do vídeo que você já baixou, então funciona também nos vídeos antigos, sem baixar nada de novo e sem criar arquivo extra na sua pasta.
- **Não pesa**: fica em cache na memória e em disco, e o sistema pode limpar o cache quando precisar de espaço.

### Continua igual

- O movimento da v0.24.0 (abas, cascatas, toque com resposta, entrada do player) segue como estava.
- Fila do player, permissões de mídia, SAF/MediaStore, extração e assinatura do APK continuam nos mesmos fluxos seguros.

Baixe somente pelo repositório oficial.

## v0.24.0

### O app ganhou movimento

- **Abas com direção**: trocar de aba agora desliza para o lado certo — ir do Início para Configurações entra pela direita, voltar entra pela esquerda. Antes era sempre o mesmo fade, igual em qualquer sentido.
- **Listas que respiram**: Favoritos, Downloads, Busca e Biblioteca entram em cascata, animam quando um item chega, sai ou muda de lugar, e deixam de aparecer prontas de uma vez.
- **Toque com resposta**: cards e botões afundam de leve (0.97) sob o dedo e voltam com mola — encostar deixou de parecer morto.
- **Player com entrada**: a tela do player sobe de baixo ao abrir, em qualquer caminho (Início, Busca, Downloads, Favoritos, Biblioteca, notificação, fila). Arte, título, barra e transporte chegam em cascata.
- **Sheets em cascata**: os chips de formato e qualidade do download e da playlist se montam um depois do outro, em vez de aparecerem prontos.

### Por dentro

- **Uma linguagem só de movimento**: camada `ui/motion` compartilhada entre Compose e Views, com os mesmos tempos (140/220/320ms) e as mesmas curvas do Material 3.
- **Nenhum gesto roubado**: o feedback de toque lê o ponteiro sem consumir o evento — clique, scroll e arrasto continuam exatamente como antes.
- **Transição do player declarada no tema**: vale para todos os pontos que abrem o player, sem repetir código em cada tela.

### Continua igual

- Início, Busca, YouTube, Downloads, Favoritos, Biblioteca e Configurações seguem com o visual novo da v0.23.x.
- Fila do player, permissões de mídia, SAF/MediaStore, extração e assinatura do APK continuam nos mesmos fluxos seguros.

Baixe somente pelo repositório oficial.

## v0.23.5

### Biblioteca com cara de Android 15

- **A aba Biblioteca foi migrada para Jetpack Compose** com Material 3: filtros por chips com contagem ao vivo, cabeçalho limpo e cards arredondados no tema dourado.
- **Tudo no lugar**: busca sem acento/caixa em pastas e arquivos, navegação entre pastas reais, criar/renomear/mover/apagar pastas, seleção múltipla por toque longo, menu de opções por faixa e modo "escolher pasta" igual gerenciador de arquivos.
- **Diálogos em Material 3**: confirmação dupla de exclusão, criação e renomeação de pastas agora usam diálogos nativos do Compose.

### Continua igual

- Início, Busca, YouTube, Downloads, Favoritos e Configurações das versões anteriores continuam com o visual novo.
- Fila do player, permissões de mídia, SAF/MediaStore e assinatura do APK seguem os mesmos fluxos seguros.

Baixe somente pelo repositório oficial.

## v0.23.4

### Início com cara de Android 15

- **A aba Início foi reescrita em Jetpack Compose** com Material 3 e o mesmo visual dourado da marca, preservando o letreiro animado com efeito LED.
- **Tudo no lugar**: colar/limpar link, reproduzir direto sem baixar, baixar vídeo ou playlist, modo de resgate automático e o card de atualização no app.
- **Diálogos em Material 3**: avisos de atualização e confirmação de rede móvel agora usam diálogos nativos do Compose.

### Continua igual

- Busca, YouTube, Downloads, Favoritos e Configurações das versões anteriores continuam com o visual novo.
- Extração, fila de playlist e assinatura do APK seguem os mesmos fluxos seguros.

Baixe somente pelo repositório oficial.

## v0.23.3

### Busca e YouTube com cara de Android 15

- **As abas Busca e YouTube foram migradas para Jetpack Compose** com Material 3 e a identidade dourada do app.
- **Busca mais limpa**: campo arredondado, botão de limpar, estados de carregamento e erro mais claros, além de cards com capa carregada via Coil e duração formatada.
- **Navegador YouTube em Compose**: WebView preservada com histórico entre trocas de aba, captura automática de login, botão voltar nativo e o botão flutuante Baixar sempre à mão em vídeos.

### Continua igual

- Downloads, Favoritos e Configurações das versões anteriores continuam com o visual novo.
- Extração, download e assinatura do APK seguem os mesmos fluxos seguros.

Baixe somente pelo repositório oficial.

## v0.23.2

### Configurações com cara de Android 15

- **A aba Configurações foi reescrita** com os componentes do Android 15: cards mais limpos, cantos arredondados e o mesmo dourado de sempre.
- **Tudo no lugar**: pasta de download, qualidade de áudio e vídeo, barrinhas do player, reprodução automática, conta do YouTube, tutorial, atualização e sobre — cada assunto continua na própria página, com escolher sendo tocar e salvar na hora.
- **Nada mudou na lógica**: as configurações valem na hora, até pra fila que está tocando.

### Continua igual

- Downloads e Favoritos das versões anteriores continuam com o mesmo visual novo.
- Download, player, letras e busca seguem os mesmos fluxos seguros.
- A assinatura e a verificação dos APKs continuam iguais às versões anteriores.

Baixe somente pelo repositório oficial.

## v0.23.1

### Favoritos com cara de Android 15

- **A aba Favoritos foi reescrita** com os componentes do Android 15: cards mais limpos, cantos arredondados e o mesmo dourado de sempre.
- **Tudo no lugar**: o contador de músicas salvas continua, favorito de link volta pro Início pra tocar ou baixar de novo, favorito de arquivo toca direto do aparelho, e o coração cheio remove com um aviso.
- **Nada mudou na lógica**: quem salva, quem remove e o que cada card faz seguem exatamente iguais.

### Continua igual

- A Central de Downloads da versão anterior continua com o mesmo visual novo.
- Download, player, letras e busca seguem os mesmos fluxos seguros.
- A assinatura e a verificação dos APKs continuam iguais às versões anteriores.

Baixe somente pelo repositório oficial.
