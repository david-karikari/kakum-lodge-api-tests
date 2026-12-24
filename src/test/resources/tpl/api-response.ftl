<#ftl output_format="HTML">
<#import "api-message.ftl" as message>
<div>Status ${data.responseCode}</div>
<@message.headers data.headers/>
<@message.body data.body!""/>
