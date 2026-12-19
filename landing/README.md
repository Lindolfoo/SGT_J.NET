# Landing page do SGT J.NET

Página de vendas estática: HTML, Tailwind CSS e um pouco de JavaScript. Não depende do backend e pode ser publicada em qualquer hospedagem de arquivos estáticos.

```
landing/
├── index.html        a página
├── css/site.css      CSS gerado pelo Tailwind (não editar à mão)
├── src/input.css     fonte do CSS: tema, cores e componentes
├── js/site.js        contato, formulário e animações
├── img/              capturas das telas (dados fictícios) e imagem de compartilhamento
└── robots.txt
```

## Antes de publicar

1. Em `js/site.js`, preencha `CONTATO.whatsapp` (só números, com DDI e DDD, ex.: `5531999998888`) ou `CONTATO.email`. O formulário monta a mensagem e abre o WhatsApp; com só o e-mail, abre o programa de e-mail. O botão flutuante de WhatsApp só aparece com o número preenchido.
2. Na seção **Resultados** do `index.html`, só entram números reais do piloto. Há um modelo comentado no próprio HTML.

## Gerar o CSS

O CSS é gerado pelo [executável do Tailwind](https://github.com/tailwindlabs/tailwindcss/releases), sem precisar de Node. Rode sempre que mudar classes no HTML ou no JS:

```bash
# baixe uma vez (Linux x64; há versões para macOS e Windows na mesma página)
curl -sLo tailwindcss https://github.com/tailwindlabs/tailwindcss/releases/download/v4.3.5/tailwindcss-linux-x64
chmod +x tailwindcss

cd landing
../tailwindcss -i src/input.css -o css/site.css --minify          # uma vez
../tailwindcss -i src/input.css -o css/site.css --watch           # enquanto edita
```

Para ver a página localmente: `python3 -m http.server -d landing 8000` e abra http://localhost:8000.

## Publicar

Qualquer hospedagem estática serve. Publique o conteúdo da pasta `landing/` (a pasta `src/` não precisa ir, mas não atrapalha):

- **Netlify / Vercel / Cloudflare Pages:** importe o repositório, deixe o comando de build vazio e use `landing` como diretório de publicação.
- **GitHub Pages:** exige repositório público (ou plano pago para repositório privado).

## Qualidade

Medido com Lighthouse 12 servindo a página localmente: desempenho 100, acessibilidade, boas práticas e SEO acima de 90, no celular e no desktop. As imagens são WebP com largura e altura definidas, carregadas sob demanda abaixo da dobra, e as animações respeitam a preferência do sistema por menos movimento.
