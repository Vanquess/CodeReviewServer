# AI 服务配置说明

## 支持的 AI 提供商

本项目现在支持两种 AI 服务提供商：

1. **OpenAI 兼容格式** (openai-compatible)
   - 包括 OpenAI API、各种 API 转发服务、DeepSeek 等
   - 配置示例已包含在 application.yml 中

2. **Anthropic** (anthropic)
   - Claude API 原生格式
   - 支持 Claude 2、Claude 3 等模型

## 配置项

在 `application.yml` 中可以配置以下参数：

```yaml
code-review:
  ai:
    # 选择 AI 提供商：openai-compatible 或 anthropic
    provider: openai-compatible
    
    # API 端点 URL
    url: http://localhost:8000/v1/chat/completions
    
    # API 密钥
    api-key: ${CODEX_API_KEY:}
    
    # 模型名称
    model: gpt-3.5-turbo
    
    # 请求超时时间（毫秒）
    timeout: 60000
```

## OpenAI 兼容配置示例

```yaml
code-review:
  ai:
    provider: openai-compatible
    url: https://api.openai.com/v1/chat/completions
    api-key: sk-xxxxxxxxxxxxx
    model: gpt-4
    timeout: 60000
```

## Anthropic 配置示例

```yaml
code-review:
  ai:
    provider: anthropic
    url: https://api.anthropic.com/v1/messages
    api-key: sk-ant-xxxxxxxxxxxxx
    model: claude-3-opus-20240229
    timeout: 60000
```

## 架构说明

```
├── AiConfig               # 配置属性绑定类
├── AiServiceConfig        # 服务选择配置
├── AiService              # AI 服务接口
│
├── ai/
│   ├── AiMessage          # 通用消息模型
│   ├── OpenAiRequest      # OpenAI 请求模型
│   ├── OpenAiResponse     # OpenAI 响应模型
│   ├── AnthropicRequest   # Anthropic 请求模型
│   └── AnthropicResponse  # Anthropic 响应模型
│
└── service/impl/
    ├── OpenAiCompatibleAiService  # OpenAI 兼容实现
    └── AnthropicAiService         # Anthropic 实现
```

## 切换 AI 提供商

只需要修改 `application.yml` 中的 `provider` 配置项即可：

- `openai-compatible` - 使用 OpenAI 格式 API
- `anthropic` - 使用 Anthropic 原生 API

同时确保其他配置项（url、api-key、model）与选择的提供商匹配。
