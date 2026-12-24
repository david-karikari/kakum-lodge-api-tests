<#ftl output_format="HTML">
<#-- Shared by the request and response attachments. Secret headers are already masked: see HttpReport. -->
<#assign maxLength = 20000>
<#-- The value of guestName or phone. Null, blank and non-text values stay visible, because tests depend on them. -->
<#assign personalData = r'("(?:guestName|phone)"\s*:\s*)(?!"\s*")"(?:[^"\\]++|\\.)*+"?'>

<#macro headers values>
<h4>Headers</h4>
<#list values as name, value>
<div>${name}: ${value!""}</div>
</#list>
</#macro>

<#macro cookies values>
<#list values as name, value>
<div>Cookie ${name}: [hidden]</div>
</#list>
</#macro>

<#macro body text>
<h4>Body</h4>
<#if text?has_content>
<#local shown = text?replace(personalData, r'$1"[hidden]"', 'r')>
<pre><#if shown?length gt maxLength>${shown[0..<maxLength]}
... ${shown?length - maxLength} more characters<#else>${shown}</#if></pre>
<#else>
<div>Empty</div>
</#if>
</#macro>
