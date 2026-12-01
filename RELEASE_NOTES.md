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
