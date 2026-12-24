<#ftl output_format="HTML">
<#import "api-message.ftl" as message>
<div>${data.method} ${data.url}</div>
<@message.headers data.headers/>
<@message.cookies data.cookies/>
<@message.body data.body!""/>
